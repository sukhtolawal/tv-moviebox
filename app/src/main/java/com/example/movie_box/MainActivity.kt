package com.example.movie_box

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.movie_box.ui.screens.HomeScreen
import com.example.movie_box.ui.screens.SeriesScreen
import com.example.movie_box.ui.screens.MovieScreen
import com.example.movie_box.ui.screens.PlayerScreen
import com.example.movie_box.ui.theme.MovieBoxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MovieBoxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    NavHost(
                        navController = navController,
                        startDestination = "home"
                    ) {
                        composable("home") {
                            HomeScreen(navController = navController)
                        }
                        composable(
                            route = "series/{subjectId}?title={title}",
                            arguments = listOf(
                                navArgument("subjectId") { type = NavType.StringType },
                                navArgument("title") { 
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { backStackEntry ->
                            val subjectId = backStackEntry.arguments?.getString("subjectId") ?: ""
                            val title = backStackEntry.arguments?.getString("title")
                            SeriesScreen(
                                subjectId = subjectId,
                                title = title,
                                onBack = { navController.popBackStack() },
                                onPlayEpisode = { seasonIndex, episodeNumber ->
                                    // API expects 1-based season and episode for series
                                    val seasonOneBased = seasonIndex + 1
                                    navController.navigate("player/${subjectId}?season=${seasonOneBased}&episode=${episodeNumber}")
                                }
                            )
                        }
                        composable(
                            route = "player/{subjectId}?season={season}&episode={episode}",
                            arguments = listOf(
                                navArgument("subjectId") { type = NavType.StringType },
                                navArgument("season") { 
                                    type = NavType.IntType
                                    defaultValue = 0
                                },
                                navArgument("episode") { 
                                    type = NavType.IntType
                                    defaultValue = 1
                                }
                            )
                        ) { backStackEntry ->
                            val subjectId = backStackEntry.arguments?.getString("subjectId") ?: ""
                            val season = backStackEntry.arguments?.getInt("season") ?: 0
                            val episode = backStackEntry.arguments?.getInt("episode") ?: 1
                            PlayerScreen(
                                subjectId = subjectId, 
                                seasonIndex = season, 
                                episodeNumber = episode, 
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = "movie/{subjectId}?title={title}",
                            arguments = listOf(
                                navArgument("subjectId") { type = NavType.StringType },
                                navArgument("title") { 
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { backStackEntry ->
                            val subjectId = backStackEntry.arguments?.getString("subjectId") ?: ""
                            val title = backStackEntry.arguments?.getString("title")
                            MovieScreen(
                                subjectId = subjectId, 
                                title = title, 
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
