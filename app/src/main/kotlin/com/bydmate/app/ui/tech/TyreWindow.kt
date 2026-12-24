package com.bydmate.app.ui.tech

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

/** The «Датчики колёс» window wherever it is hosted; shown while it is open. */
@Composable
fun TyreWindow(viewModel: TyreIdsViewModel = hiltViewModel()) {
    TyreIdsDialog(
        state = viewModel.ui() ?: return,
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
