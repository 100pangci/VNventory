package com.vnventory.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vnventory.app.data.local.VNventoryDatabase
import com.vnventory.app.data.image.CoverWarmer
import com.vnventory.app.data.mapper.toDomain
import com.vnventory.app.data.remote.vndb.*
import com.vnventory.app.data.repository.*
import com.vnventory.app.domain.model.*
import com.vnventory.app.ui.add.AddFlowViewModel
import com.vnventory.app.ui.add.AddFlowEvent
import com.vnventory.app.ui.detail.CopyDetailViewModel
import com.vnventory.app.ui.orders.OrderDetailViewModel
import com.vnventory.app.ui.edit.CopyEditViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID
import com.vnventory.app.domain.text.MessageKey
import com.vnventory.app.domain.text.message

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ViewModelRegressionTest {
    private lateinit var db: VNventoryDatabase
    private lateinit var collection: CollectionRepository
    private lateinit var purchases: PurchaseRepository
    private val store = ViewModelStore()
    @Before fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), VNventoryDatabase::class.java).allowMainThreadQueries().build()
        collection = CollectionRepository(db, db.ownedCopyDao(), db.vnCacheDao(), db.expenseDao(), Dispatchers.Unconfined)
        purchases = PurchaseRepository(db, db.purchaseOrderDao(), db.expenseDao(), db.ownedCopyDao(), Dispatchers.Unconfined)
    }
    @After fun close() { store.clear(); db.close(); Dispatchers.resetMain() }

    private fun TestScope.addVm(api: VndbService, coverWarmer: CoverWarmer = CoverWarmer.None): AddFlowViewModel {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb") }
        return AddFlowViewModel(VnRepository(api, db.vnCacheDao(), Dispatchers.Unconfined), collection, purchases, SettingsRepository(dataStore), null, coverWarmer)
            .also { store.put("add", it); backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { it.uiState.collect() } }
    }

    private fun TestScope.settings(): SettingsRepository {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return SettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        })
    }

    @Test fun `搜索加载下一页去重且失败可重试不丢第一页`() = runTest {
        var failNext = true
        val vm = addVm(object : FakeVndb() {
            override suspend fun searchVn(query: String, page: Int, results: Int): VndbVnResponse {
                if (page == 2 && failNext) { failNext = false; throw java.io.IOException("offline") }
                return if (page == 1) VndbVnResponse(listOf(VndbVnDto("v1")), more = true)
                else VndbVnResponse(listOf(VndbVnDto("v1"), VndbVnDto("v2")))
            }
        })
        vm.onQueryChange("A")
        advanceTimeBy(351)
        vm.uiState.first { it.search.page == 1 }
        vm.loadMore()
        val failed = vm.uiState.first { it.search.error != null }
        assertEquals(listOf("v1"), failed.search.results.map { it.id })
        vm.retrySearch()
        val ready = vm.uiState.first { it.search.page == 2 }
        assertEquals(listOf("v1", "v2"), ready.search.results.map { it.id })
        assertFalse(ready.search.hasMore)
    }

    @Test fun `切换VN后旧响应不可覆盖或造成错绑`() = runTest {
        val entered = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        val vm = addVm(object : FakeVndb() {
            override suspend fun getReleases(vnId: String, page: Int, results: Int): VndbReleaseResponse {
                if (vnId == "v1") { entered.complete(Unit); withContext(NonCancellable) { gate.await() } }
                return VndbReleaseResponse(listOf(VndbReleaseDto(if (vnId == "v1") "r1" else "r2", title = vnId)))
            }
        })
        vm.selectVn(VndbVnDto("v1").toDomain())
        entered.await()
        vm.backToSearch()
        vm.selectVn(VndbVnDto("v2").toDomain())
        val ready = vm.uiState.first { it.selectedVn?.id == "v2" && it.releases.releases.any { r -> r.id == "r2" } }
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("r2"), vm.uiState.value.releases.releases.map { it.id })
        vm.selectRelease(ready.releases.releases.single().copy(vnId = "v1", id = "r1"))
        assertNull(vm.uiState.value.form.releaseId)
    }

    @Test fun `快速切换搜索取消旧请求且清空不再显示旧结果`() = runTest {
        val entered = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        val vm = addVm(object : FakeVndb() {
            override suspend fun searchVn(query: String, page: Int, results: Int): VndbVnResponse {
                if (query == "A") { entered.complete(Unit); withContext(NonCancellable) { gate.await() } }
                return VndbVnResponse(listOf(VndbVnDto(if (query == "A") "v1" else "v2")))
            }
        })
        vm.onQueryChange("A"); advanceTimeBy(351); entered.await()
        vm.onQueryChange("B"); advanceTimeBy(351)
        vm.uiState.first { it.search.results.any { v -> v.id == "v2" } }
        gate.complete(Unit); advanceUntilIdle()
        assertEquals(listOf("v2"), vm.uiState.value.search.results.map { it.id })
        vm.onQueryChange("")
        vm.uiState.first { it.search.query.isEmpty() && it.search.results.isEmpty() }
    }

    @Test fun `订单费用保存错误可见保留表单并能恢复重试`() = runTest {
        val id = purchases.createOrder(PurchaseOrder(0, "Batch", null, null, "JPY", null, 0, 0))
        val vm = OrderDetailViewModel(purchases, id)
        store.put("order", vm)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        vm.uiState.first { it.detail != null }
        vm.openNewExpense(); vm.onExpenseCategoryChange(ExpenseCategory.INTERNATIONAL_SHIPPING); vm.onExpenseAmountChange("100")
        // A global ledger overflow is checked inside the write transaction, after form validation.
        val copy = OwnedCopy(0,"v1",null,"A","Manual",null,Long.MAX_VALUE,"JPY",CopyCondition.USED,null,null,null,null,null,0,0)
        val copyId = collection.addCopies(listOf(copy)).single()
        vm.saveExpense()
        assertEquals(message(MessageKey.AMOUNT_TOTAL_OVERFLOW), vm.actionError.first { it != null })
        assertTrue(vm.uiState.first { !it.savingExpense }.editor.open)
        assertTrue(purchases.observeOrderDetail(id).first()!!.expenses.isEmpty())
        collection.delete(copyId)
        vm.saveExpense()
        vm.uiState.first { !it.editor.open && !it.savingExpense }
        assertEquals(100L, purchases.observeOrderDetail(id).first()!!.expenses.single().amountMinor)
        assertNull(vm.actionError.value)
    }

    @Test fun `收藏编辑失败不崩溃不修改记录并能修正后保存`() = runTest {
        val copy = OwnedCopy(0,"v1",null,"A","Manual",null,10,"JPY",CopyCondition.USED,null,null,null,null,null,0,0)
        val ids = collection.addCopies(listOf(copy, copy))
        val vm = CopyEditViewModel(collection, VnRepository(FakeVndb(), db.vnCacheDao(), Dispatchers.Unconfined), purchases, ids[0], settings(), CoverWarmer.None)
        store.put("edit", vm)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        vm.uiState.first { !it.loading && it.copy != null }
        vm.onPriceChange(Long.MAX_VALUE.toString())
        var saved = false
        vm.save { saved = true }
        assertNotNull(vm.actionError.first { it != null })
        assertFalse(saved)
        assertEquals(10L, collection.getById(ids[0])!!.priceMinor)
        assertEquals(Long.MAX_VALUE.toString(), vm.uiState.first { !it.saving }.form.priceText)
        vm.onPriceChange("20")
        val success = CompletableDeferred<Unit>()
        vm.save { saved = true; success.complete(Unit) }
        success.await()
        assertTrue(saved)
        assertEquals(20L, collection.getById(ids[0])!!.priceMinor)
    }

    @Test fun `新购入保存日语标题且表单更新不能改掉所选版本`() = runTest {
        val vm = addVm(object : FakeVndb() {
            override suspend fun getVn(vnId: String) = VndbVnDto(vnId, title = "Romanized", alttitle = "日本語の題名")
            override suspend fun getReleases(vnId: String, page: Int, results: Int) = VndbReleaseResponse(listOf(
                VndbReleaseDto("r1", title = "Limited", alttitle = "初回限定版", official = true,
                    vns = listOf(VndbVnDto("v1"), VndbVnDto("v2"), VndbVnDto("v3"))),
                VndbReleaseDto("r2", title = "Fan Edition", official = false),
            ))
        })
        vm.selectVn(VndbVnDto("v1", title = "Romanized", alttitle = "日本語の題名").toDomain())
        val ready = vm.uiState.first { !it.releases.loading && it.releases.releases.isNotEmpty() }
        assertEquals(listOf("r1"), ready.releases.releases.map { it.id })
        assertEquals(3, ready.releases.releases.single().includedVnCount)
        vm.selectRelease(ready.releases.releases.single().copy(official = false))
        assertNull(vm.uiState.value.form.releaseId)
        vm.selectRelease(ready.releases.releases.single())
        val selected = vm.uiState.first { it.form.releaseId == "r1" }.form
        vm.onPurchaseFormChange(selected.copy(releaseId = "r2", releaseTitle = "Wrong", priceText = "6800", currency = "jpy", quantity = 2))
        vm.uiState.first { it.form.quantity == 2 }
        assertEquals("r1", vm.uiState.value.form.releaseId)
        vm.save()
        val event = vm.events.first() as AddFlowEvent.Saved
        assertEquals(2, event.copyIds.size)
        event.copyIds.forEach { id ->
            val copy = collection.getById(id)!!
            assertEquals("v1", copy.vnId)
            assertEquals("r1", copy.releaseId)
            assertEquals("日本語の題名", copy.vnTitle)
            assertEquals("初回限定版", copy.releaseTitle)
            assertEquals("日本語の題名", copy.vnOriginalTitle)
            assertEquals("Romanized", copy.vnRomanizedTitle)
            assertEquals("初回限定版", copy.releaseOriginalTitle)
            assertEquals("Limited", copy.releaseRomanizedTitle)
            assertEquals(6800L, copy.priceMinor)
            assertEquals("JPY", copy.currency)
        }
    }

    @Test fun `旧收藏只按当前版本补全一次且同版另一盒离线可读`() = runTest {
        val requests = mutableListOf<String>()
        val api = object : FakeVndb() {
            override suspend fun getRelease(releaseId: String): VndbReleaseDto {
                requests += releaseId
                return VndbReleaseDto(releaseId, title = "Refreshed", vns = listOf(
                    VndbVnDto("v1", "One", "作品一"), VndbVnDto("v2", "Two", "作品二"),
                ))
            }
        }
        val repo = VnRepository(api, db.vnCacheDao(), Dispatchers.Unconfined)
        repo.fetchReleases("v1") // 旧版缓存只有版本资料和已浏览作品的关联
        val copy = OwnedCopy(0, "v1", "r1", "Snapshot", "Old BOX", null, 3000, "JPY", CopyCondition.USED,
            null, null, null, null, null, 0, 0)
        val ids = collection.addCopies(listOf(copy, copy))
        assertTrue(requests.isEmpty())
        for (id in ids) {
            val vm = CopyDetailViewModel(collection, repo, purchases, id)
            store.put("detail-$id", vm)
            val state = vm.uiState.first { it.release?.includedVnCount != null || it.releaseContentsFailed }
            assertEquals(listOf("作品一", "作品二"), state.release!!.includedVns.map { it.originalTitle })
            assertEquals("Bundle", state.release.legacyTitle)
            assertEquals(copy.copy(id = id), collection.getById(id))
        }
        assertEquals(listOf("r1"), requests)
        assertTrue(db.vnCacheDao().isLinked("v1", "r1"))
        assertFalse(db.vnCacheDao().isLinked("v2", "r1"))
    }

    @Test fun `无缓存时手动版本不联网且旧版查询失败可重试并缓存单款`() = runTest {
        var requests = 0
        val repo = VnRepository(object : FakeVndb() {
            override suspend fun getRelease(releaseId: String): VndbReleaseDto {
                if (++requests == 1) throw java.io.IOException("offline")
                return VndbReleaseDto(releaseId, vns = listOf(VndbVnDto("v1", "Only")))
            }
        }, db.vnCacheDao(), Dispatchers.Unconfined)
        repo.fetchReleases("v1")
        val copy = OwnedCopy(0, "v1", "r1", "A", "Original", null, null, "JPY", CopyCondition.USED,
            null, null, null, null, null, 0, 0)
        val ids = collection.addCopies(listOf(copy, copy.copy(releaseId = null)))
        db.vnCacheDao().clearVnCache()
        db.vnCacheDao().clearReleaseCache()
        val manual = CopyDetailViewModel(collection, repo, purchases, ids.last())
        store.put("manual", manual)
        assertTrue(manual.uiState.first { !it.loading }.copy!!.isManualRelease)
        assertEquals(0, requests)
        val vm = CopyDetailViewModel(collection, repo, purchases, ids.first())
        store.put("retry", vm)
        assertEquals("Original", vm.uiState.first { it.releaseContentsFailed }.copy!!.releaseTitle)
        vm.retryReleaseContents()
        val loaded = vm.uiState.first { it.release?.includedVnCount == 1 }
        assertFalse(loaded.releaseContentsFailed)
        assertEquals("Only", loaded.release!!.includedVns.single().originalTitle)
        assertFalse(db.vnCacheDao().isLinked("v1", "r1"))
        val reopened = CopyDetailViewModel(collection, repo, purchases, ids.first())
        store.put("reopened", reopened)
        assertEquals(1, reopened.uiState.first { !it.loading }.release!!.includedVnCount)
        assertEquals(2, requests)
    }

    @Test fun `保存收藏后预热所选封面缓存`() = runTest {
        val warmed = mutableListOf<String?>()
        val vm = addVm(FakeVndb(), coverWarmer = CoverWarmer { warmed += it })
        val vn = VndbVnDto(
            "v1",
            title = "A",
            image = VndbImageDto(url = "https://t.vndb.org/cv/12/79412.jpg"),
        ).toDomain()
        vm.selectVn(vn)
        vm.selectManualVersion()
        vm.onManualTitleChange("Manual")
        vm.save()
        assertTrue(vm.events.first() is AddFlowEvent.Saved)
        assertEquals(listOf("https://t.vndb.org/cv/12/79412.jpg"), warmed)
    }

    @Test fun `绑定版本后预热版本封面缓存`() = runTest {
        val warmed = mutableListOf<String?>()
        val releaseDto = VndbReleaseDto(
            "r1",
            title = "First",
            images = listOf(VndbImageDto(type = "pkgfront", url = "https://t.vndb.org/cv/52/96852.jpg")),
        )
        val vnRepo = VnRepository(object : FakeVndb() {
            override suspend fun getReleases(vnId: String, page: Int, results: Int) = VndbReleaseResponse(listOf(releaseDto))
        }, db.vnCacheDao(), Dispatchers.Unconfined)
        vnRepo.fetchReleases("v1")
        val copy = OwnedCopy(0, "v1", null, "A", "Manual", null, null, "JPY", CopyCondition.USED, null, null, null, null, null, 0, 0)
        val id = collection.addCopies(listOf(copy)).single()
        val vm = CopyEditViewModel(collection, vnRepo, purchases, id, settings(), CoverWarmer { warmed += it })
        store.put("warm-edit", vm)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        vm.uiState.first { !it.loading && it.copy != null }
        vm.bindTo(vnRepo.getCachedRelease("r1", "v1")!!)
        vm.uiState.first { it.copy?.releaseId == "r1" }
        assertEquals(listOf("https://t.vndb.org/cv/52/96852.jpg"), warmed)
    }

    @Test fun `常用店铺实时进入新增编辑表单但改名删除不改历史快照`() = runTest {
        val settings = settings()
        settings.addShopChannel("駿河屋")
        val vnRepo = VnRepository(FakeVndb(), db.vnCacheDao(), Dispatchers.Unconfined)
        val add = AddFlowViewModel(vnRepo, collection, purchases, settings, null, CoverWarmer.None)
        store.put("shop-add", add)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { add.uiState.collect() }
        add.uiState.first { it.shopChannels == listOf("駿河屋") }
        add.selectVn(VndbVnDto("v1", title = "A").toDomain())
        add.selectManualVersion()
        add.onManualTitleChange("Manual")
        add.onShopChange("駿河屋")
        add.save()
        val copyId = (add.events.first() as AddFlowEvent.Saved).copyIds.single()
        assertEquals("駿河屋", collection.getById(copyId)!!.shop)
        settings.renameShopChannel("駿河屋", "メルカリ")
        add.uiState.first { it.shopChannels == listOf("メルカリ") }
        assertEquals("駿河屋", collection.getById(copyId)!!.shop)
        val edit = CopyEditViewModel(collection, vnRepo, purchases, copyId, settings, CoverWarmer.None)
        store.put("shop-edit", edit)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { edit.uiState.collect() }
        val loaded = edit.uiState.first { !it.loading && it.shopChannels == listOf("メルカリ") }
        assertEquals("駿河屋", loaded.form.shop)
        edit.onShopChange("メルカリ")
        val saved = CompletableDeferred<Unit>()
        edit.save { saved.complete(Unit) }
        saved.await()
        settings.removeShopChannel("メルカリ")
        edit.uiState.first { it.shopChannels.isEmpty() }
        assertEquals("メルカリ", collection.getById(copyId)!!.shop)
    }
}
