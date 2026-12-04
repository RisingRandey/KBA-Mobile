package ru.kba.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Store(val number: String, val city: String, val region: String, val territory: String,
                 val address: String, val cameras: Int, val checked: String)

private val demoStores = listOf(
    Store("10000", "Щёлково", "Московская область", "ЦЕНТР", "Демонстрационный адрес", 12, "Сегодня, 09:42"),
    Store("10002", "Новозыбков", "Брянская область", "ЦЕНТР", "Демонстрационный адрес", 8, "Сегодня, 09:15"),
    Store("10003", "Сочи", "Краснодарский край", "ЮГ", "Демонстрационный адрес", 16, "Вчера, 18:20"),
    Store("10006", "Самара", "Самарская область", "ВОЛГА", "Демонстрационный адрес", 10, "Сегодня, 08:51"),
    Store("10007", "Дзержинск", "Нижегородская область", "ЦЕНТР", "Демонстрационный адрес", 6, "Нет данных")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KbaApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KbaApp() {
    var selected by remember { mutableStateOf<Store?>(null) }
    var query by remember { mutableStateOf("") }
    var territory by remember { mutableStateOf("Все территории") }
    val territories = listOf("Все территории", "ЦЕНТР", "ЮГ", "ВОЛГА")
    val filtered = demoStores.filter {
        (territory == "Все территории" || it.territory == territory) &&
        (query.isBlank() || it.number.contains(query, true) || it.city.contains(query, true) || it.region.contains(query, true))
    }
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFFB51F2A), secondary = Color(0xFF30343B))) {
        Scaffold(topBar = {
            TopAppBar(
                title = { Column {
                    Text(if (selected == null) "К&Б Камеры" else "Магазин №${selected!!.number}", fontWeight = FontWeight.Bold)
                    Text(if (selected == null) "Видеоаналитика · демонстрационный режим" else selected!!.city, fontSize = 12.sp)
                } },
                navigationIcon = { if (selected != null) IconButton(onClick = { selected = null }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                } }
            )
        }) { padding ->
            if (selected == null) {
                Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1F1))) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Прототип интерфейса", fontWeight = FontWeight.Bold, color = Color(0xFF8F1720))
                            Text("Показаны тестовые данные. Подключение к внутренней системе пока отключено.")
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Search, null) }, label = { Text("Магазин, город или регион") },
                        singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        territories.forEach { item ->
                            FilterChip(selected = territory == item, onClick = { territory = item }, label = { Text(item) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Магазины · ${filtered.size}", fontWeight = FontWeight.SemiBold)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                        items(filtered) { store ->
                            StoreCard(store) { selected = store }
                        }
                    }
                }
            } else {
                StoreDetail(selected!!, padding)
            }
        }
    }
}

@Composable
private fun StoreCard(store: Store, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("№${store.number} · ${store.city}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(store.region, color = Color.Gray, fontSize = 13.sp)
                Text("${store.territory}  ·  ${store.cameras} камер", fontSize = 13.sp)
                Text("Последняя проверка: ${store.checked}", color = Color.Gray, fontSize = 12.sp)
            }
            Text("›", fontSize = 28.sp, color = Color(0xFFB51F2A))
        }
    }
}

@Composable
private fun StoreDetail(store: Store, padding: PaddingValues) {
    Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
        Text(store.address, color = Color.Gray)
        Spacer(Modifier.height(8.dp))
        Text("Камеры · ${store.cameras}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("Здесь будет сетка последних кадров с камер магазина после подключения согласованного API.",
            color = Color.Gray, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp))
        val count = maxOf(store.cameras, 1)
        repeat((count + 1) / 2) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(2) { col ->
                    val n = row * 2 + col + 1
                    if (n <= count) {
                        Card(Modifier.weight(1f).height(112.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFE9EBEF))) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("CAM $n", fontWeight = FontWeight.Bold)
                                    Text("Нет подключения", fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }
                    } else Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
