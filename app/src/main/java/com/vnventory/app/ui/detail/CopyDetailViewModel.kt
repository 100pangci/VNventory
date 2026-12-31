package com.vnventory.app.ui.detail

import com.vnventory.app.ui.ActionViewModel
import kotlinx.coroutines.flow.catch
import androidx.lifecycle.viewModelScope
import com.vnventory.app.core.AppResult
import com.vnventory.app.data.repository.CollectionRepository
import com.vnventory.app.data.repository.PurchaseRepository
import com.vnventory.app.data.repository.VnRepository
import com.vnventory.app.di.AppContainer
import com.vnventory.app.domain.cost.CopyCost
import com.vnventory.app.domain.model.OrderDetail
import com.vnventory.app.domain.model.OwnedCopy
import com.vnventory.app.domain.model.ReleaseInfo
import com.vnventory.app.domain.model.VnInfo
import com.vnventory.app.domain.model.copyOrdinal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update

data class CopyDetailUiState(
    val loading: Boolean = true,
    val notFound: Boolean = false,
    val copy: OwnedCopy? = null,
    val release: ReleaseInfo? = null,
    val vn: VnInfo? = null,
    val orderDetail: OrderDetail? = null,
    val ordinal: Int? = null,
    val releaseContentsFailed: Boolean = false,
) {
    /** 若该盒属于某订单：实时计算的分摊后成本 */
    val cost: CopyCost? get() = copy?.let { orderDetail?.costFor(it.id) }
    val costIncomplete: Boolean get() = copy?.priceMinor == null ||
        orderDetail?.breakdown?.let { it.issues.isNotEmpty() || it.unallocatedTotals.isNotEmpty() } == true

    /** 展示用封面：缓存中的 Release 包装图 > 收藏快照 > VN 封面 */
    val coverUrl: String?
        get() = copy?.let { c ->
            release?.displayImage() ?: c.coverUrl ?: vn?.imageUrl
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CopyDetailViewModel(
    private val collectionRepository: CollectionRepository,
    private val vnRepository: VnRepository,
    private val purchaseRepository: PurchaseRepository,
    private val copyId: Long,
) : ActionViewModel() {
    constructor(container: AppContainer, copyId: Long) : this(
        container.collectionRepository, container.vnRepository, container.purchaseRepository, copyId,
    )

    private data class ReleaseState(val release: ReleaseInfo?, val failed: Boolean = false)
    private val retry = MutableStateFlow(0)

    fun retryReleaseContents() = retry.update { it + 1 }

    private fun observeRelease(copy: OwnedCopy): Flow<ReleaseState> {
        val releaseId = copy.releaseId ?: return flowOf(ReleaseState(null))
        return vnRepository.observeOwnedRelease(copy.vnId, releaseId).distinctUntilChanged().flatMapLatest { cached ->
            if (!cached?.includedVns.isNullOrEmpty()) {
                flowOf(ReleaseState(cached))
            } else {
                retry.transformLatest {
                    // 先显示购买快照和已有版本资料，网络失败只影响名单。
                    emit(ReleaseState(cached))
                    if (vnRepository.fetchReleaseContents(copy.vnId, releaseId) is AppResult.Failure) {
                        emit(ReleaseState(cached, failed = true))
                    }
                }
            }
        }
    }

    val uiState: StateFlow<CopyDetailUiState> = collectionRepository.observeById(copyId)
        .flatMapLatest { copy ->
            if (copy == null) {
                flowOf(CopyDetailUiState(loading = false, notFound = true))
            } else {
                combine(
                    vnRepository.observeCachedVn(copy.vnId),
                    observeRelease(copy),
                    copy.orderId?.let { purchaseRepository.observeOrderDetail(it) } ?: flowOf(null),
                    collectionRepository.observeByVn(copy.vnId),
                ) { vn, releaseState, orderDetail, siblings ->
                    CopyDetailUiState(
                        loading = false,
                        copy = copy,
                        release = releaseState.release,
                        releaseContentsFailed = releaseState.failed,
                        vn = vn,
                        orderDetail = orderDetail,
                        ordinal = siblings.copyOrdinal(copy),
                    )
                }
            }
        }
        .catch { reportError(it); emit(CopyDetailUiState(loading = false)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CopyDetailUiState())

    fun delete(onDeleted: () -> Unit) {
        launchAction {
            collectionRepository.delete(copyId)
            onDeleted()
        }
    }
}
