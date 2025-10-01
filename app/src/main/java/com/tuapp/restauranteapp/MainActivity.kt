package com.tuapp.restauranteapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private var refreshKey = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dbHelper = DatabaseHelper(this)

        setContent { MainScreen(dbHelper, refreshKey) }
    }

    // Se llama cuando la actividad recibe un nuevo Intent
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        refreshKey++ // Cambia la key para forzar recarga
        val dbHelper = DatabaseHelper(this)
        setContent { MainScreen(dbHelper, refreshKey) }
    }
}

@Composable
fun MainScreen(dbHelper: DatabaseHelper, refreshKey: Int) {
    val context = LocalContext.current

    // Estados de UI
    var menuText by remember { mutableStateOf("Cargando menú...") }
    var secondOptions by remember { mutableStateOf(listOf<String>()) }
    var pricePerMenu by remember { mutableStateOf(0.0) }
    val quantities = remember { mutableStateMapOf<String, Int>() }
    var cliente by remember { mutableStateOf("") }
    val total by derivedStateOf { quantities.values.sum() * pricePerMenu }

    // Recarga menú
    LaunchedEffect(refreshKey) {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery("SELECT entrada, segundo, precio FROM menus LIMIT 1", null)
        if (cursor.moveToFirst()) {
            val entrada = cursor.getString(0)
            val segundos = cursor.getString(1)
            pricePerMenu = cursor.getDouble(2)
            menuText = "Menú del día:\nEntrada: $entrada\nPrecio: S/ $pricePerMenu"
            secondOptions = segundos.split("/").filter { it.isNotBlank() }
            secondOptions.forEach { quantities[it] = 0 }
        } else {
            menuText = "Menú del día aún no creado"
            secondOptions = emptyList()
        }
        cursor.close()
        db.close()
    }

    // Fondo con imagen
    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Image(
            painter = painterResource(id = R.drawable.fondo), // imagen en drawable
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Contenido con scroll
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Restaurante",
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        "\uD83E\uDDC6 La Casa Del Sabor \uD83C\uDF72",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                onClick = { context.startActivity(Intent(context, CreateMenuActivity::class.java)) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Crear Menú") }

            OutlinedTextField(
                value = cliente,
                onValueChange = { cliente = it },
                label = { Text("Nombre del Cliente") },
                modifier = Modifier.fillMaxWidth()
            )

            if (secondOptions.isNotEmpty()) {
                Text("Selecciona los segundos y la cantidad:", style = MaterialTheme.typography.titleMedium)
                secondOptions.forEach { second ->
                    var selected by remember { mutableStateOf(false) }
                    var qty by remember { mutableStateOf(0) }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = {
                                    selected = it
                                    if (!it) qty = 0
                                    quantities[second] = qty
                                }
                            )
                            Text(second, modifier = Modifier.weight(1f))
                            Row {
                                Button(onClick = { if (selected) { qty++; quantities[second] = qty } }) { Text("+") }
                                Text(qty.toString(), modifier = Modifier.padding(horizontal = 8.dp))
                                Button(onClick = { if (selected && qty > 0) { qty--; quantities[second] = qty } }) { Text("-") }
                            }
                            Text("S/ ${qty * pricePerMenu}")
                        }
                    }
                }

                Text("Total: S/ $total", style = MaterialTheme.typography.titleMedium)
            }

            Button(
                onClick = {
                    if (cliente.isBlank()) {
                        menuText = "⚠️ Ingrese el nombre del cliente"
                        return@Button
                    }

                    // Filtrar solo los segundos seleccionados con cantidad > 0
                    val detalle = quantities.filter { it.value > 0 }
                        .map { "${it.key}:${it.value}" }
                        .joinToString(";")

                    if (detalle.isEmpty()) {
                        menuText = "⚠️ Seleccione al menos un segundo"
                        return@Button
                    }

                    val db = dbHelper.writableDatabase
                    val cursor = db.rawQuery("SELECT id FROM menus LIMIT 1", null)
                    if (cursor.moveToFirst()) {
                        val menuId = cursor.getInt(0)
                        db.execSQL(
                            "INSERT INTO ventas (menu_id, cliente, fecha, detalle, total) VALUES (?, ?, date('now'), ?, ?)",
                            arrayOf(menuId, cliente, detalle, total)
                        )
                        menuText = "✅ Venta registrada para $cliente\n$detalle\nTotal: S/ $total"

                        // Limpiar campos
                        secondOptions.forEach { quantities[it] = 0 }
                        cliente = ""
                    } else {
                        menuText = "⚠️ No hay menú del día"
                    }
                    cursor.close()
                    db.close()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Registrar Venta")
            }

            Button(onClick = { context.startActivity(Intent(context, ReportActivity::class.java)) },
                modifier = Modifier.
                fillMaxWidth()) { Text("Ver Pedidos Registrados") }
        }
    }
}
