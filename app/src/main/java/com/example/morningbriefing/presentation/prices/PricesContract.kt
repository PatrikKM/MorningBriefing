package com.example.morningbriefing.presentation.prices

import com.example.morningbriefing.domain.model.AppError
import com.example.morningbriefing.domain.model.PriceWatchItem

data class PricesData(
    val watches: List<PriceWatchItem>,
    val isCheckingPrices: Boolean,
    val isAddDialogOpen: Boolean
)

sealed interface PricesUiState {
    data object Loading : PricesUiState
    data class Success(val data: PricesData) : PricesUiState
    data class Error(val errorType: AppError) : PricesUiState
}

sealed interface PricesUiEvent {
    data class ShowMessage(val message: String) : PricesUiEvent
}
