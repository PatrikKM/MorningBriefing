package com.example.morningbriefing.presentation.prices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.morningbriefing.data.repository.BriefingDataRepository
import com.example.morningbriefing.data.repository.PriceWatchRepository
import com.example.morningbriefing.domain.model.AppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PricesViewModel @Inject constructor(
    private val priceWatchRepository: PriceWatchRepository,
    private val briefingDataRepository: BriefingDataRepository
) : ViewModel() {

    private val checkingFlow = MutableStateFlow(false)
    private val addDialogFlow = MutableStateFlow(false)

    private val _events = MutableSharedFlow<PricesUiEvent>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<PricesUiState> = combine(
        priceWatchRepository.observeAll(),
        checkingFlow,
        addDialogFlow
    ) { watches, isChecking, dialogOpen ->
        PricesUiState.Success(
            PricesData(
                watches = watches,
                isCheckingPrices = isChecking,
                isAddDialogOpen = dialogOpen
            )
        ) as PricesUiState
    }.catch { throwable ->
        emit(PricesUiState.Error(AppError.DatabaseError(throwable.message)))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PricesUiState.Loading
    )

    fun openAddDialog() {
        addDialogFlow.value = true
    }

    fun dismissAddDialog() {
        addDialogFlow.value = false
    }

    fun addPriceWatch(name: String, url: String, targetPriceInput: String) {
        viewModelScope.launch {
            val cleanUrl = url.trim()
            val targetPrice = targetPriceInput
                .replace(" ", "")
                .replace(",", ".")
                .toDoubleOrNull()

            if (name.isBlank() || !cleanUrl.startsWith("https://") || targetPrice == null || targetPrice <= 0.0) {
                _events.emit(
                    PricesUiEvent.ShowMessage("Zadejte název, HTTPS adresu produktu a platnou cílovou cenu.")
                )
                return@launch
            }

            priceWatchRepository.addWatch(
                productName = name,
                productUrl = cleanUrl,
                targetPriceCzk = targetPrice
            )
            addDialogFlow.value = false
            _events.emit(PricesUiEvent.ShowMessage("Sledování ceny přidáno."))
        }
    }

    fun toggleWatchActive(id: Long, active: Boolean) {
        viewModelScope.launch {
            priceWatchRepository.setActive(id, active)
        }
    }

    fun deleteWatch(id: Long) {
        viewModelScope.launch {
            priceWatchRepository.deleteWatch(id)
        }
    }

    fun checkPricesNow() {
        if (checkingFlow.value) return
        viewModelScope.launch {
            if (!briefingDataRepository.isNetworkConnected()) {
                _events.emit(PricesUiEvent.ShowMessage("Telefon je bez připojení k internetu."))
                return@launch
            }
            checkingFlow.value = true
            runCatching {
                priceWatchRepository.checkAllActivePrices()
            }.onSuccess { drops ->
                val message = if (drops.isEmpty()) {
                    "Ceny zkontrolovány, žádný nový pokles pod cílový limit."
                } else {
                    "Nalezen pokles ceny u ${drops.size} produktů!"
                }
                _events.emit(PricesUiEvent.ShowMessage(message))
            }.onFailure {
                _events.emit(PricesUiEvent.ShowMessage("Kontrola cen se nezdařila."))
            }
            checkingFlow.value = false
        }
    }
}
