package com.example.navigationlab

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.navigationlab.data.local.DatabaseProvider
import com.example.navigationlab.data.preferences.UserPreferencesRepository
import com.example.navigationlab.data.remote.RetrofitClient
import com.example.navigationlab.data.remote.datasource.StudentRemoteDataSource
import com.example.navigationlab.data.repository.DefaultLocationRepository
import com.example.navigationlab.data.repository.DefaultStudentRepository
import com.example.navigationlab.data.repository.FavoriteRepository
import com.example.navigationlab.ui.detail.DetailViewModel
import com.example.navigationlab.ui.favorites.FavoritesViewModel
import com.example.navigationlab.ui.home.HomeViewModel
import com.example.navigationlab.ui.location.LocationViewModel
import com.example.navigationlab.ui.screens.DetailScreen
import com.example.navigationlab.ui.screens.FavoritesScreen
import com.example.navigationlab.ui.screens.HomeScreen
import com.example.navigationlab.ui.screens.LocationScreen
import com.example.navigationlab.ui.screens.ProfileScreen
import com.google.android.gms.location.LocationServices

@Composable
fun NavigationLabApp() {
    val context = LocalContext.current.applicationContext

    val remoteDataSource = remember { StudentRemoteDataSource(RetrofitClient.apiService) }
    val repository = remember { DefaultStudentRepository(remoteDataSource) }

    val preferencesRepository = remember { UserPreferencesRepository(context) }
    val favoriteRepository = remember {
        FavoriteRepository(DatabaseProvider.getDatabase(context).favoriteStudentDao())
    }

    val locationRepository = remember {
        DefaultLocationRepository(
            context = context,
            client = LocationServices.getFusedLocationProviderClient(context)
        )
    }

    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            val homeVM: HomeViewModel = viewModel(
                factory = HomeViewModel.factory(repository, preferencesRepository)
            )

            val homeUiState by homeVM.uiState.collectAsStateWithLifecycle()
            val searchQuery by homeVM.searchQuery.collectAsStateWithLifecycle()

            HomeScreen(
                uiState = homeUiState,
                onStudentClick = { id -> navController.navigate(Routes.detail(id)) },
                onRetry = homeVM::retry,
                searchQuery = searchQuery,
                onSearchQueryChange = homeVM::onSearchQueryChange,
                onRefresh = homeVM::refresh,
                onOpenProfile = { navController.navigate(Routes.PROFILE) },
                onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                onToggleLocation = { navController.navigate(Routes.LOCATION)}
            )
        }

        composable(Routes.LOCATION){
            val locationViewModel: LocationViewModel = viewModel(
                factory = LocationViewModel.factory(locationRepository)
            )

            LocationScreen(
                viewModel = locationViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.DETAIL,
            arguments = listOf(
                navArgument("studentId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val studentId =
                backStackEntry.arguments?.getInt("studentId") ?: 0

            val viewModelKita: DetailViewModel =
                viewModel(factory = DetailViewModel.factory(repository, favoriteRepository))

            val detailUiState by viewModelKita.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(studentId) {
                viewModelKita.loadStudent(studentId)
            }

            DetailScreen(
                onBack = { navController.popBackStack() },
                uiState = detailUiState,
                onToggleFavorite = viewModelKita::toggleFavorite
            )
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.FAVORITES) {
            val favoritesVM: FavoritesViewModel = viewModel(
                factory = FavoritesViewModel.factory(favoriteRepository, preferencesRepository)
            )

            val favoritesUiState by favoritesVM.uiState.collectAsStateWithLifecycle()

            FavoritesScreen(
                uiState = favoritesUiState,
                onStudentClick = { id -> navController.navigate(Routes.detail(id)) },
                onSortAscendingChange = favoritesVM::onSortAscendingChange,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
