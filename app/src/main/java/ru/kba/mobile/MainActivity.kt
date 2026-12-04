package ru.kba.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.kba.mobile.data.ApiFactory
import ru.kba.mobile.data.AuthResponse
import ru.kba.mobile.data.AuthStore
import ru.kba.mobile.data.ScreenshotDto
import ru.kba.mobile.data.StoreDto

private val BrandRed = Color(0xFFB51F2A)
private val Ink = Color(0xFF20232A)
private val Muted = Color(0xFF737780)
private const val IMAGE_BASE = "https://kba.krasnoe-beloe.ru:1083"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val authStore = AuthStore(applicationContext)
        val api = ApiFactory.create(authStore)
        setContent { KbaApp(authStore, api) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KbaApp(authStore: AuthStore, api: ru.kba.mobile.data.KbaApi) {
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf(authStore.user()) }
    var selectedStore by remember { mutableStateOf<StoreDto?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var stores by remember { mutableStateOf<List<StoreDto>>(emptyList()) }
    var totalStores by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(0) }
    var canLoadMore by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }
    var loginLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var territory by remember { mutableStateOf("Все территории") }
    var refreshSeconds by remember { mutableIntStateOf(20) }
    var autoRefresh by remember { mutableStateOf(true) }
    var screenshots by remember { mutableStateOf<List<ScreenshotDto>>(emptyList()) }
    var imageToShow by remember { mutableStateOf<ScreenshotDto?>(null) }

    suspend fun loadStores(reset: Boolean) {
        if (loading) return
        loading = true
        error = null
        try {
            val targetPage = if (reset) 1 else page + 1
            val response = api.stores(targetPage, 30)
            stores = if (reset) response.results else stores + response.results
            totalStores = response.count
            page = targetPage
            canLoadMore = response.next != null && response.results.isNotEmpty()
        } catch (t: Throwable) {
            error = readableError(t)
        } finally {
            loading = false
        }
    }

    suspend fun loadScreenshots(store: StoreDto) {
        try {
            screenshots = api.screenshots(store.displayNumber)
                .groupBy { it.cameraLabel() }
                .values
                .mapNotNull { group -> group.maxByOrNull { it.datetime.orEmpty() } }
                .sortedBy { it.cameraLabel().filter(Char::isDigit).toIntOrNull() ?: Int.MAX_VALUE }
            error = null
        } catch (t: Throwable) {
            error = readableError(t)
        }
    }

    LaunchedEffect(user?.userId) {
        if (user != null && stores.isEmpty()) loadStores(reset = true)
    }

    LaunchedEffect(selectedStore?.displayNumber, autoRefresh, refreshSeconds) {
        val store = selectedStore ?: return@LaunchedEffect
        loadScreenshots(store)
        while (autoRefresh) {
            delay(refreshSeconds * 1000L)
            loadScreenshots(store)
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = BrandRed,
            onPrimary = Color.White,
            secondary = Ink,
            background = Color(0xFFF6F6F8),
            surface = Color.White
        )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                when {
                                    user == null -> "KBA Mobile"
                                    showSettings -> "Настройки"
                                    selectedStore != null -> "Магазин №${selectedStore!!.displayNumber}"
                                    else -> "К&Б Камеры"
                                },
                                fontWeight = FontWeight.Bold
                            )
                            if (user != null && !showSettings && selectedStore == null) {
                                Text(user?.fullName ?: user?.login ?: "Видеоаналитика", fontSize = 11.sp, color = Muted)
                            } else if (selectedStore != null) {
                                Text(selectedStore?.city.orEmpty(), fontSize = 11.sp, color = Muted)
                            }
                        }
                    },
                    navigationIcon = {
                        if (selectedStore != null || showSettings) {
                            IconButton(onClick = {
                                if (showSettings) showSettings = false else selectedStore = null
                                error = null
                            }) { Icon(Icons.Default.ArrowBack, contentDescription = "Назад") }
                        }
                    },
                    actions = {
                        if (user != null && selectedStore == null && !showSettings) {
                            IconButton(onClick = { showSettings = true }) {
                                Icon(Icons.Default.Settings, contentDescription = "Настройки")
                            }
                        }
                        if (selectedStore != null) {
                            IconButton(onClick = { scope.launch { loadScreenshots(selectedStore!!) } }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Обновить")
                            }
                        }
                    }
                )
            }
        ) { padding ->
            when {
                user == null -> LoginScreen(
                    login = login,
                    onLoginChange = { login = it },
                    password = password,
                    onPasswordChange = { password = it },
                    loading = loginLoading,
                    error = error,
                    onSubmit = {
                        if (login.isBlank() || password.isBlank()) {
                            error = "Введите логин и пароль"
                        } else {
                            scope.launch {
                                loginLoading = true
                                error = null
                                try {
                                    val result = api.login(mapOf("login" to login.trim(), "password" to password))
                                    if (result.isBlocked == true) error = "Учётная запись заблокирована"
                                    else if (result.userId <= 0 || result.userGroup.isBlank()) error = "Сервер вернул неполные данные авторизации"
                                    else {
                                        authStore.save(result)
                                        user = result
                                        password = ""
                                        stores = emptyList()
                                        page = 0
                                        loadStores(reset = true)
                                    }
                                } catch (t: Throwable) {
                                    error = readableError(t)
                                } finally {
                                    loginLoading = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.padding(padding)
                )
                showSettings -> SettingsScreen(
                    refreshSeconds = refreshSeconds,
                    onRefreshChange = { refreshSeconds = it },
                    autoRefresh = autoRefresh,
                    onAutoRefreshChange = { autoRefresh = it },
                    onLogout = {
                        authStore.clear()
                        user = null
                        selectedStore = null
                        showSettings = false
                        stores = emptyList()
                        screenshots = emptyList()
                    },
                    modifier = Modifier.padding(padding)
                )
                selectedStore != null -> StoreDetailScreen(
                    store = selectedStore!!,
                    screenshots = screenshots,
                    error = error,
                    onImageClick = { imageToShow = it },
                    authStore = authStore,
                    modifier = Modifier.padding(padding)
                )
                else -> StoreListScreen(
                    stores = stores,
                    total = totalStores,
                    query = query,
                    onQueryChange = { query = it },
                    territory = territory,
                    onTerritoryChange = { territory = it },
                    loading = loading,
                    canLoadMore = canLoadMore,
                    error = error,
                    onOpenStore = { selectedStore = it },
                    onLoadMore = { scope.launch { loadStores(reset = false) } },
                    onRefresh = { scope.launch { loadStores(reset = true) } },
                    modifier = Modifier.padding(padding)
                )
            }
        }

        imageToShow?.let { shot ->
            AlertDialog(
                onDismissRequest = { imageToShow = null },
                confirmButton = { TextButton(onClick = { imageToShow = null }) { Text("Закрыть") } },
                title = { Text(shot.cameraLabel()) },
                text = {
                    Column {
                        CameraImage(shot, authStore, Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 420.dp))
                        shot.datetime?.let { Text(it, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
                    }
                }
            )
        }
    }
}

@Composable
private fun LoginScreen(
    login: String,
    onLoginChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    loading: Boolean,
    error: String?,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize().background(Color(0xFFF6F6F8)).padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(shape = RoundedCornerShape(24.dp), color = BrandRed, modifier = Modifier.size(76.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("KBA Mobile", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text("Корпоративное видеонаблюдение", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(
            value = login, onValueChange = onLoginChange,
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Корпоративный логин") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password, onValueChange = onPasswordChange,
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Пароль") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        }
        Spacer(Modifier.height(18.dp))
        Button(onClick = onSubmit, enabled = !loading, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            else Text("Войти", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Text("Используйте только собственную корпоративную учётную запись", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun StoreListScreen(
    stores: List<StoreDto>, total: Int, query: String, onQueryChange: (String) -> Unit,
    territory: String, onTerritoryChange: (String) -> Unit, loading: Boolean,
    canLoadMore: Boolean, error: String?, onOpenStore: (StoreDto) -> Unit,
    onLoadMore: () -> Unit, onRefresh: () -> Unit, modifier: Modifier = Modifier
) {
    val territories = listOf("Все территории") + stores.mapNotNull { it.territory?.takeIf(String::isNotBlank) }.distinct().sorted()
    val filtered = stores.filter { store ->
        (territory == "Все территории" || store.territory == territory) &&
            (query.isBlank() || listOfNotNull(store.displayNumber, store.city, store.region, store.address).any { it.contains(query, true) })
    }
    Column(modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        OutlinedTextField(
            value = query, onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            label = { Text("Номер, город, регион или адрес") }, singleLine = true
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            territories.forEach { item ->
                FilterChip(selected = territory == item, onClick = { onTerritoryChange(item) }, label = { Text(item) })
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Магазины", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Text("${filtered.size} из $total", color = Muted, fontSize = 12.sp)
            IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Обновить список") }
        }
        if (error != null) ErrorBanner(error)
        if (stores.isEmpty() && loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (stores.isEmpty()) "Нет данных" else "Ничего не найдено", color = Muted)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 24.dp, top = 4.dp)) {
                items(filtered, key = { "${it.id}-${it.displayNumber}" }) { store -> StoreCard(store, onClick = { onOpenStore(store) }) }
                if (canLoadMore || loading) {
                    item {
                        OutlinedButton(onClick = onLoadMore, enabled = !loading && canLoadMore, modifier = Modifier.fillMaxWidth()) {
                            if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text("Загрузить ещё")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreCard(store: StoreDto, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = Color(0xFFFFECEE), shape = RoundedCornerShape(12.dp), modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(store.displayNumber.takeLast(3), color = BrandRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("№${store.displayNumber} · ${store.city.orEmpty()}", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                Text(store.displayAddress, color = Muted, fontSize = 12.sp, maxLines = 2)
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    store.territory?.let { Text(it, color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    Text("${store.cameraCount ?: 0} камер", color = Muted, fontSize = 11.sp)
                }
                store.lastCheck?.let { Text("Проверка: $it", color = Muted, fontSize = 10.sp) }
            }
            Text("›", color = BrandRed, fontSize = 28.sp)
        }
    }
}

@Composable
private fun StoreDetailScreen(
    store: StoreDto, screenshots: List<ScreenshotDto>, error: String?,
    onImageClick: (ScreenshotDto) -> Unit, authStore: AuthStore, modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Card(Modifier.fillMaxWidth().padding(top = 8.dp), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(14.dp)) {
                Text(store.displayAddress, fontWeight = FontWeight.SemiBold, color = Ink)
                Text("${store.city.orEmpty()} · ${store.region.orEmpty()} · ${store.territory.orEmpty()}", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    InfoMetric("Камер", store.cameraCount?.toString() ?: "—")
                    InfoMetric("Проверено", store.checkedCount?.toString() ?: "—")
                    InfoMetric("Открыт", store.dateOpened ?: "—")
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Последние кадры", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Text("${screenshots.size} камер", color = Muted, fontSize = 12.sp)
        }
        if (error != null) ErrorBanner(error)
        if (screenshots.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Muted, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Кадры не получены", color = Muted)
                    Text("Проверьте доступ к корпоративной сети или VPN", color = Muted, fontSize = 11.sp)
                }
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(screenshots, key = { it.id ?: it.url }) { shot ->
                    Card(onClick = { onImageClick(shot) }, shape = RoundedCornerShape(13.dp)) {
                        Column {
                            CameraImage(shot, authStore, Modifier.fillMaxWidth().height(112.dp))
                            Column(Modifier.padding(9.dp)) {
                                Text(shot.cameraLabel(), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(shot.datetime ?: "Время неизвестно", color = Muted, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraImage(shot: ScreenshotDto, authStore: AuthStore, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val imageUrl = if (shot.url.startsWith("http")) shot.url else IMAGE_BASE + shot.url
    val request = remember(imageUrl) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .addHeader("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
            .apply { authStore.authorizationHeader()?.let { addHeader("Authorization", it) } }
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .crossfade(true)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = shot.cameraLabel(),
        modifier = modifier.background(Color(0xFFE9EBEF)),
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun SettingsScreen(
    refreshSeconds: Int, onRefreshChange: (Int) -> Unit,
    autoRefresh: Boolean, onAutoRefreshChange: (Boolean) -> Unit,
    onLogout: () -> Unit, modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Обновление кадров", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Автоматически", modifier = Modifier.weight(1f))
                    Switch(checked = autoRefresh, onCheckedChange = onAutoRefreshChange)
                }
                Text("Интервал", color = Muted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(top = 8.dp)) {
                    listOf(10, 20, 30, 60).forEach { seconds ->
                        FilterChip(selected = refreshSeconds == seconds, onClick = { onRefreshChange(seconds) }, label = { Text("${seconds}с") })
                    }
                }
            }
        }
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Подключение", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Для работы требуется доступ к корпоративному сервису. При подключении извне может понадобиться корпоративный VPN.", color = Muted, fontSize = 13.sp)
            }
        }
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Выйти из учётной записи")
        }
        Text("KBA Mobile 1.0.0 · нативное приложение", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun InfoMetric(label: String, value: String) {
    Column {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink)
        Text(label, color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(color = Color(0xFFFFEEEE), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(message, color = Color(0xFF9C1C25), fontSize = 12.sp, modifier = Modifier.padding(11.dp))
    }
}

private fun readableError(t: Throwable): String {
    val message = t.message.orEmpty()
    return when {
        message.contains("Unable to resolve host", true) -> "Сервер недоступен. Проверьте интернет или VPN."
        message.contains("timeout", true) -> "Сервер долго не отвечает. Попробуйте ещё раз."
        message.contains("CLEARTEXT", true) -> "Сервер отклонил небезопасное соединение."
        else -> message.ifBlank { "Не удалось выполнить запрос. Проверьте подключение и повторите попытку." }.take(220)
    }
}
