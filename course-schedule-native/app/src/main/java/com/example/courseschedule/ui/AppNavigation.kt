package com.example.courseschedule.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import com.example.courseschedule.ui.brutal.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.courseschedule.CourseScheduleApplication
import com.example.courseschedule.domain.today
import com.example.courseschedule.ui.home.HomeWidgetRequest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.courseschedule.ui.academic.AcademicLoginViewModel
import com.example.courseschedule.ui.academic.AcademicWebLoginScreen
import com.example.courseschedule.ui.editor.CourseEditorScreen
import com.example.courseschedule.ui.editor.CourseEditorViewModel
import com.example.courseschedule.ui.home.HomeScreen
import com.example.courseschedule.ui.home.HomeViewModel
import com.example.courseschedule.ui.settings.SettingsScreen
import com.example.courseschedule.ui.settings.SettingsViewModel

private object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val ACADEMIC_WEB_LOGIN = "academic_web_login"
    const val EDIT =
        "edit/{courseId}?weekday={weekday}&startSection={startSection}" +
            "&endSection={endSection}&week={week}"

    fun edit(courseId: Long) = "edit/$courseId"
    fun addCourse(weekday: Int, startSection: Int, endSection: Int, week: Int) =
        "edit/0?weekday=$weekday&startSection=$startSection" +
            "&endSection=$endSection&week=$week"
}

@Composable
fun CourseScheduleApp(
    link: AppLink? = null,
    onLinkHandled: () -> Unit = {}
) {
    val navController = rememberNavController()
    val appContext = LocalContext.current.applicationContext
    var homeWidgetRequest by remember { mutableStateOf<HomeWidgetRequest?>(null) }
    val leaveGuard = remember { LeaveGuard() }
    // 有未保存内容时先问，用户确认后再跳
    var confirmLink by remember { mutableStateOf<AppLink?>(null) }
    val linkScope = rememberCoroutineScope()
    val activity = LocalActivity.current as? ComponentActivity ?: return

    CompositionLocalProvider(LocalLeaveGuard provides leaveGuard) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            fadeIn(animationSpec = tween(220, delayMillis = 40)) +
                slideInHorizontally(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> width / 10 }
                )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(150)) +
                slideOutHorizontally(
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> -width / 16 }
                )
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(200, delayMillis = 30)) +
                slideInHorizontally(
                    animationSpec = tween(250, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> -width / 12 }
                )
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(150)) +
                slideOutHorizontally(
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> width / 10 }
                )
        }
    ) {
        composable(Routes.HOME) {
            val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val appStyle by viewModel.appStyle.collectAsStateWithLifecycle()
            val academicViewModel: AcademicLoginViewModel = viewModel(
                viewModelStoreOwner = activity,
                factory = AcademicLoginViewModel.Factory
            )
            val academicState by academicViewModel.uiState.collectAsStateWithLifecycle()
            HomeScreen(
                state = state,
                academicState = academicState,
                onPageChanged = viewModel::onPagerDateChanged,
                onEditCourse = { navController.navigate(Routes.edit(it)) },
                onAddCourse = { weekday, startSection, endSection, week ->
                    navController.navigate(
                        Routes.addCourse(weekday, startSection, endSection, week)
                    )
                },
                onSetWeekOverview = viewModel::setWeekOverview,
                onSettings = { navController.navigate(Routes.SETTINGS) },
                onAcademicAccount = { navController.navigate(Routes.ACADEMIC_WEB_LOGIN) },
                themeMode = themeMode,
                onThemeModeChange = viewModel::setThemeMode,
                appStyle = appStyle,
                onAppStyleChange = viewModel::setAppStyle,
                widgetRequest = homeWidgetRequest,
                onWidgetRequestHandled = { homeWidgetRequest = null }
            )
        }

        composable(
            route = Routes.EDIT,
            arguments = listOf(
                navArgument("courseId") { type = NavType.LongType },
                navArgument("weekday") {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument("startSection") {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument("endSection") {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument("week") {
                    type = NavType.IntType
                    defaultValue = 0
                }
            )
        ) { backStackEntry ->
            val courseId = backStackEntry.arguments?.getLong("courseId") ?: 0L
            val weekday = backStackEntry.arguments?.getInt("weekday") ?: 0
            val startSection = backStackEntry.arguments?.getInt("startSection") ?: 0
            val endSection = backStackEntry.arguments?.getInt("endSection") ?: 0
            val week = backStackEntry.arguments?.getInt("week") ?: 0
            val viewModel: CourseEditorViewModel = viewModel(
                key = "editor-$courseId-$weekday-$startSection-$endSection-$week",
                factory = CourseEditorViewModel.factory(
                    courseId = courseId,
                    initialWeekday = weekday,
                    initialStartSection = startSection,
                    initialEndSection = endSection,
                    initialWeek = week
                )
            )
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            CourseEditorScreen(
                state = state,
                isNew = courseId == 0L,
                hasUnsavedChanges = viewModel.hasUnsavedChanges(state),
                onUpdate = viewModel::update,
                onSave = viewModel::save,
                onDelete = viewModel::delete,
                onBack = navController::popBackStack,
                onSaved = navController::popBackStack
            )
        }

        composable(Routes.SETTINGS) {
            val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            SettingsScreen(
                state = state,
                onSave = viewModel::save,
                onDeleteAllCourses = viewModel::deleteAllCourses,
                onCreateSemester = viewModel::createSemester,
                onSelectSemester = viewModel::selectSemester,
                onSetSemesterStart = viewModel::setSemesterStart,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ACADEMIC_WEB_LOGIN) {
            val viewModel: AcademicLoginViewModel = viewModel(
                viewModelStoreOwner = activity,
                factory = AcademicLoginViewModel.Factory
            )
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            AcademicWebLoginScreen(
                state = state,
                onSessionCaptured = { cookieHeader ->
                    viewModel.importWebCookies(cookieHeader)
                    navController.popBackStack()
                },
                onAcademicSync = viewModel::syncWebAcademicInfo,
                onAutoSyncChange = viewModel::setAutoSyncEnabled,
                onWebSessionConnected = viewModel::recheckAfterWebConnection,
                onBack = { navController.popBackStack() }
            )
        }

    }
    }

    // 小组件跳转：先回到首页（关掉设置、编辑页等），再翻到那一天、打开那门课。
    suspend fun openLink(target: AppLink) {
        navController.popBackStack(Routes.HOME, inclusive = false)
        when (target) {
            is AppLink.Day -> homeWidgetRequest = HomeWidgetRequest.Day(target.date)
            is AppLink.Course -> {
                val exists = (appContext as? CourseScheduleApplication)
                    ?.container?.courseRepository?.getById(target.id) != null
                if (exists) {
                    navController.navigate(Routes.edit(target.id)) { launchSingleTop = true }
                } else {
                    // 小组件还没来得及刷新、课已经删了：打开今天
                    homeWidgetRequest = HomeWidgetRequest.Day(today())
                }
            }
        }
    }

    // 必须放在 NavHost 之后，保证导航图已经建好。
    LaunchedEffect(link) {
        val target = link ?: return@LaunchedEffect
        if (leaveGuard.reason != null) {
            confirmLink = target
        } else {
            openLink(target)
        }
        // 最后再清空：清空会让这个 LaunchedEffect 以新 key 重启
        onLinkHandled()
    }

    confirmLink?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmLink = null },
            title = { Text("离开当前页面？") },
            text = { Text(leaveGuard.reason ?: "当前页面的内容会丢失。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLink = null
                    linkScope.launch { openLink(target) }
                }) { Text("仍然前往", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLink = null }) { Text("留在这里") }
            }
        )
    }
}
