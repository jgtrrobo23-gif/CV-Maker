package com.example.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.FolioContainer
import com.example.ui.editor.CvEditorScreen
import com.example.ui.editor.CvEditorViewModel
import com.example.ui.home.StudioHomeScreen
import com.example.ui.home.StudioHomeViewModel
import com.example.ui.preview.TemplatePreviewScreen
import com.example.ui.preview.TemplatePreviewViewModel
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data class EditorRoute(val cvId: String)

@Serializable
data class PreviewRoute(val cvId: String)

@Composable
fun FolioAppNav(container: FolioContainer) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = HomeRoute
    ) {
        composable<HomeRoute> {
            val vm: StudioHomeViewModel = viewModel(
                factory = StudioHomeViewModel.Factory(container.repository)
            )
            StudioHomeScreen(
                viewModel = vm,
                onOpenEditor = { cvId -> navController.navigate(EditorRoute(cvId)) },
                onOpenPreview = { cvId -> navController.navigate(PreviewRoute(cvId)) }
            )
        }

        composable<EditorRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<EditorRoute>()
            val vm: CvEditorViewModel = viewModel(
                factory = CvEditorViewModel.Factory(
                    cvId = route.cvId,
                    repository = container.repository,
                    aiAssistant = container.aiAssistant
                )
            )
            CvEditorScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onPreviewPdf = { cvId -> navController.navigate(PreviewRoute(cvId)) }
            )
        }

        composable<PreviewRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<PreviewRoute>()
            val vm: TemplatePreviewViewModel = viewModel(
                factory = TemplatePreviewViewModel.Factory(
                    cvId = route.cvId,
                    repository = container.repository,
                    pdfGenerator = container.pdfGenerator,
                    pdfPreviewRenderer = container.pdfPreviewRenderer,
                    cacheDir = container.cacheDir
                )
            )
            TemplatePreviewScreen(
                viewModel = vm,
                onBackToEditor = { navController.popBackStack() }
            )
        }
    }
}
