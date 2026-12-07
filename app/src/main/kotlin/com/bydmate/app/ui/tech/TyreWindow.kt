package com.bydmate.app.ui.tech

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** The «Датчики колёс» window wherever it is hosted; shown while [TyreIdsViewModel.open]. */
@Composable
fun TyreWindow(viewModel: TyreIdsViewModel = hiltViewModel()) {
    val open by viewModel.open.collectAsStateWithLifecycle()
    val state by viewModel.window.collectAsStateWithLifecycle()
    if (!open) return
    TyreIdsDialog(
        state = state,
        actions = TyreIdsActions(
            onTake = viewModel::takeFromCar,
            onSave = viewModel::editSet,
            onWrite = viewModel::write,
            onUndo = viewModel::undo,
            onStep = viewModel::logStep,
            onParkAgain = viewModel::onParkAgain,
            onProbe = viewModel::probe,
        ),
        onDismiss = viewModel::closeDialog,
    )
}
