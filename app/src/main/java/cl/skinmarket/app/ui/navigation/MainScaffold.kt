package cl.skinmarket.app.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import cl.skinmarket.app.di.AppContainer
import cl.skinmarket.app.ui.MarketViewModel
import cl.skinmarket.app.ui.admin.*
import cl.skinmarket.app.ui.auth.*
import cl.skinmarket.app.ui.carrito.CartScreen
import cl.skinmarket.app.ui.detalle.*
import cl.skinmarket.app.ui.home.HomeScreen
import cl.skinmarket.app.ui.inventario.InventoryScreen
import cl.skinmarket.app.ui.perfil.ProfileScreen
import cl.skinmarket.app.ui.registro.RegistroScreen
import cl.skinmarket.app.ui.theme.SkinMarketTheme

fun <T : ViewModel> factory(create: () -> T) =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <V : ViewModel> create(modelClass: Class<V>): V = create() as V
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(container: AppContainer, onEndpoint: (String) -> Unit) {
    val market: MarketViewModel =
        viewModel(
            factory =
                factory { MarketViewModel(container.market, container.local, container.dataScope) }
        )
    val state by market.state.collectAsStateWithLifecycle()
    val preferences by market.preferences.collectAsStateWithLifecycle()
    val view = androidx.compose.ui.platform.LocalView.current
    val lightBars =
        preferences.theme == "light" ||
            preferences.theme == "system" && !androidx.compose.foundation.isSystemInDarkTheme()
    SideEffect {
        (view.context as? android.app.Activity)?.let { activity ->
            androidx.core.view.WindowCompat.getInsetsController(activity.window, view)
                .isAppearanceLightStatusBars = lightBars
        }
    }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "mercado"
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.error, state.message) {
        (state.error ?: state.message)?.let {
            snackbar.showSnackbar(it)
            market.clearMessage()
        }
    }
    fun open(path: String) {
        nav.navigate(path) { launchSingleTop = true }
    }
    fun add(id: String) {
        if (state.user == null) open("login") else market.add(id)
    }
    SkinMarketTheme(preferences.theme) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row {
                            Text(
                                "SKINMARKET",
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                " PRO",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    },
                    navigationIcon = {
                        if (route !in listOf("mercado", "carrito", "inventario", "perfil"))
                            IconButton(onClick = { nav.popBackStack() }) {
                                Icon(Icons.Outlined.ArrowBack, "Volver")
                            }
                    },
                )
            },
            bottomBar = {
                NavigationBar {
                    listOf(
                            Triple("mercado", "Mercado", Icons.Outlined.Storefront),
                            Triple("carrito", "Carrito", Icons.Outlined.ShoppingCart),
                            Triple("inventario", "Inventario", Icons.Outlined.Inventory2),
                            Triple("perfil", "Perfil", Icons.Outlined.PersonOutline),
                        )
                        .forEach { (path, label, icon) ->
                            NavigationBarItem(
                                selected = route == path,
                                onClick = {
                                    nav.navigate(path) {
                                        popUpTo(nav.graph.startDestinationId)
                                        launchSingleTop = true
                                    }
                                },
                                icon = {
                                    if (path == "carrito" && state.cart.isNotEmpty())
                                        BadgedBox(
                                            badge = {
                                                Badge {
                                                    Text(
                                                        state.cart.sumOf { it.quantity }.toString()
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(icon, label)
                                        }
                                    else Icon(icon, label)
                                },
                                label = {
                                    Text(
                                        label,
                                        style =
                                            MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                letterSpacing = 0.sp,
                                            ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                if (container.demo)
                    Text(
                        "DEMO LOCAL · SIN SERVIDOR",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                NavHost(
                    navController = nav,
                    startDestination = "mercado",
                    modifier = Modifier.weight(1f),
                ) {
                    composable("mercado") {
                        HomeScreen(
                            state,
                            preferences,
                            container::imageUrl,
                            { open("detalle/$it") },
                            ::add,
                            market::refresh,
                        )
                    }
                    listOf("login", "registro").forEach { path ->
                        composable(path) {
                            val auth: AuthViewModel =
                                viewModel(factory = factory { AuthViewModel(container.market) })
                            val authState by auth.state.collectAsStateWithLifecycle()
                            LaunchedEffect(state.user) {
                                if (state.user != null && nav.currentDestination?.route == path)
                                    nav.navigate("mercado") {
                                        popUpTo(nav.graph.startDestinationId)
                                        launchSingleTop = true
                                    }
                            }
                            if (path == "registro")
                                RegistroScreen(
                                    authState,
                                    state.error,
                                    auth::field,
                                    { auth.submit(true) },
                                    { open("login") },
                                    demo = container.demo,
                                )
                            else
                                LoginScreen(
                                    authState,
                                    false,
                                    state.error,
                                    auth::field,
                                    { auth.submit(false) },
                                    { open("registro") },
                                    demo = container.demo,
                                )
                        }
                    }
                    composable("detalle/{id}") { backStack ->
                        val id = backStack.arguments?.getString("id") ?: return@composable
                        val detail: DetailViewModel =
                            viewModel(factory = factory { DetailViewModel(container.market, id) })
                        val detailState by detail.state.collectAsStateWithLifecycle()
                        DetailScreen(
                            detailState,
                            preferences.currency,
                            container::imageUrl,
                            state.busy || state.offline,
                            { add(id) },
                            detail::reload,
                        )
                    }
                    composable("carrito") {
                        CartScreen(
                            state,
                            preferences.currency,
                            container::imageUrl,
                            market::quantity,
                            market::buy,
                            { open("login") },
                            { open("mercado") },
                        )
                    }
                    composable("inventario") {
                        InventoryScreen(
                            state,
                            preferences.currency,
                            container::imageUrl,
                            { open("login") },
                            market::refresh,
                        )
                    }
                    composable("perfil") {
                        ProfileScreen(
                            state,
                            preferences,
                            container.endpoint,
                            market::preference,
                            { open("login") },
                            market::logout,
                            { open("admin") },
                            market::topUp,
                            onEndpoint,
                            demo = container.demo,
                        )
                    }
                    composable("admin") {
                        val admin: AdminViewModel =
                            viewModel(factory = factory { AdminViewModel(container.market) })
                        val form by admin.state.collectAsStateWithLifecycle()
                        AdminScreen(state, form, admin, preferences.currency)
                    }
                }
            }
        }
    }
}
