package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Obra
import com.example.ui.viewmodel.MaterialMetric
import com.example.ui.viewmodel.ObraViewModel
import com.example.ui.viewmodel.ProductItem
import com.example.ui.viewmodel.calculateDaysBetween
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.core.content.FileProvider

fun sendWhatsAppMessage(context: Context, phoneNumber: String, message: String) {
    try {
        var formattedPhone = phoneNumber.replace("[^0-9]".toRegex(), "")
        if (!formattedPhone.startsWith("55") && formattedPhone.length >= 10) {
            formattedPhone = "55$formattedPhone"
        }
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$formattedPhone&text=" + URLEncoder.encode(message, "UTF-8"))
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Erro ao abrir o WhatsApp: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
    }
}

fun copyUriToInternalStorage(context: Context, uri: Uri): Uri? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val fileName = "img_${System.currentTimeMillis()}.jpg"
        val file = File(context.filesDir, fileName)
        val outputStream = FileOutputStream(file)
        inputStream.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }
        Uri.fromFile(file)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun createTempImageFile(context: Context): File {
    val fileName = "img_temp_${System.currentTimeMillis()}.jpg"
    return File(context.cacheDir, fileName)
}

@Composable
fun BiometricLoginScreen(
    viewModel: ObraViewModel,
    registeredFingerprints: Set<String>,
    onAuthenticate: () -> Unit
) {
    var isSimulatingScan by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableStateOf(0f) }
    var selectedSupervisor by remember { mutableStateOf(registeredFingerprints.firstOrNull() ?: "Nilton") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val context = LocalContext.current

    LaunchedEffect(isSimulatingScan) {
        if (isSimulatingScan) {
            errorMessage = null
            for (p in 1..100) {
                kotlinx.coroutines.delay(12)
                scanProgress = p / 100f
            }
            isSimulatingScan = false
            onAuthenticate()
            Toast.makeText(context, "Acesso Autorizado: Bem-vindo, $selectedSupervisor!", Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surfaceColorAtElevation(8.dp)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Enterprise Title in displays
            Text(
                text = "EDF IMPER",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Controle de Obras & Estanqueidade",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Beautiful fingerprint sensor button
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSimulatingScan) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    )
                    .border(
                        BorderStroke(
                            width = 2.dp,
                            color = if (isSimulatingScan) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        ),
                        shape = CircleShape
                    )
                    .clickable(enabled = !isSimulatingScan) {
                        isSimulatingScan = true
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isSimulatingScan) {
                    CircularProgressIndicator(
                        progress = { scanProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 4.dp
                    )
                }
                
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = "Sensor Biométrico",
                    tint = if (isSimulatingScan) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    modifier = Modifier.size(80.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (isSimulatingScan) "Lendo digital... ${ (scanProgress * 100).toInt() }%" else "Toque no sensor digital para validar acesso",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isSimulatingScan) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )

            errorMessage?.let { msg ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Supervisor selection card to simulate
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "IDENTIDADES COM ACESSO DIGITAL:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (registeredFingerprints.isEmpty()) {
                        Text("Nenhuma digital cadastrada.", color = MaterialTheme.colorScheme.error)
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            registeredFingerprints.forEach { name ->
                                val isSelected = selectedSupervisor == name
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .background(
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedSupervisor = name }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: ObraViewModel) {
    val context = LocalContext.current
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isDetailedView by viewModel.isDetailedView.collectAsState()
    val obrasList by viewModel.allObras.collectAsState()
    val materialSummary by viewModel.materialSummary.collectAsState()
    val startReminders by viewModel.startReminders.collectAsState()
    val testReminders by viewModel.testReminders.collectAsState()

    // Form inputs observed from viewmodel
    val clientName by viewModel.clientName.collectAsState()
    val clientAddress by viewModel.clientAddress.collectAsState()
    val serviceType by viewModel.serviceType.collectAsState()
    val startDate by viewModel.startDate.collectAsState()
    val endDate by viewModel.endDate.collectAsState()
    val status by viewModel.status.collectAsState()
    val description by viewModel.description.collectAsState()
    val selectedWorkers by viewModel.selectedWorkers.collectAsState()
    
    val hasWaterTightnessTest by viewModel.hasWaterTightnessTest.collectAsState()
    val testStartDate by viewModel.testStartDate.collectAsState()
    val testEndDate by viewModel.testEndDate.collectAsState()
    val testInitialVolume by viewModel.testInitialVolume.collectAsState()
    val testFinalVolume by viewModel.testFinalVolume.collectAsState()
    val isTestFinished by viewModel.isTestFinished.collectAsState()

    val addedProducts by viewModel.addedProducts.collectAsState()
    val hasPostConstruction by viewModel.hasPostConstruction.collectAsState()
    val postConstructionNotes by viewModel.postConstructionNotes.collectAsState()
    val photos by viewModel.photos.collectAsState()
    val observations by viewModel.observations.collectAsState()
    val editingId by viewModel.editingId.collectAsState()

    // Screen Tabs/Navigation: 0 = Dashboard (Graficos & lembretes), 1 = Lista, 2 = Nova Obra/Editar
    var selectedTab by remember { mutableStateOf(1) }
    var showAboutDialog by remember { mutableStateOf(false) }
    
    // Zoom photo dialogue state
    var zoomedPhoto by remember { mutableStateOf<String?>(null) }

    // List of pre-defined mock construction photos to cycle through nicely
    val mockPhotos = listOf(
        Pair("Impermeabilização Cobertura", Brush.linearGradient(listOf(Color(0xFF2F80ED), Color(0xFF56CCF2)))),
        Pair("Teste de Carga Hidráulica", Brush.linearGradient(listOf(Color(0xFF11998e), Color(0xFF38ef7d)))),
        Pair("Preparo de Boleado de Canto", Brush.linearGradient(listOf(Color(0xFFF2C94C), Color(0xFFF2994A)))),
        Pair("Aplicação Manta Asfáltica", Brush.linearGradient(listOf(Color(0xFF4f3b21), Color(0xFF8d6e63)))),
        Pair("Inspeção de Dreno de Canto", Brush.linearGradient(listOf(Color(0xFFEB5757), Color(0xFF000000)))),
        Pair("Tratamento de Fissura", Brush.linearGradient(listOf(Color(0xFF7B1FA2), Color(0xFFE040FB)))),
        Pair("Varrição do Substrato", Brush.linearGradient(listOf(Color(0xFF434343), Color(0xFF000000)))),
        Pair("Finalização de Regularização", Brush.linearGradient(listOf(Color(0xFFeef2f3), Color(0xFF8e9eab))))
    )

    val isBiometricLoginEnabled = false
    val isUserAuthenticated = true
    val registeredFingerprints = emptySet<String>()

    if (false) {
        // Biometrics bypassed
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Handyman,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "EDF IMPER",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            "v0.2",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    "Aplicador Responsável: Sidnei",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                    }
                },
                actions = {
                    // List Style Switch (Only show in Obras list view)
                    if (selectedTab == 1) {
                        IconButton(
                            onClick = { viewModel.toggleDetailedView() },
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isDetailedView) Icons.Default.GridView else Icons.Outlined.FormatListBulleted,
                                contentDescription = "Alternar Visualização",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Dark Mode Switch
                    IconButton(onClick = { viewModel.toggleDarkMode() }) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Alternar Tema",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }

                    // About Application Button
                    IconButton(onClick = { showAboutDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Sobre o Aplicativo",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
                )
            )
        },
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Analytics, contentDescription = "Resumo") },
                    label = { Text("Resumo") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Engineering, contentDescription = "Obras") },
                    label = { Text("Obras") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(if (editingId == null) Icons.Default.AddHomeWork else Icons.Default.EditCalendar, contentDescription = "Form") },
                    label = { Text(if (editingId == null) "Cadastrar" else "Editar") }
                )
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    materialSummary = materialSummary,
                    allObras = obrasList,
                    startReminders = startReminders,
                    testReminders = testReminders,
                    onStartObraClick = { obra ->
                        viewModel.editObra(obra)
                        selectedTab = 2
                    },
                    onFinishTestClick = { obra ->
                        viewModel.editObra(obra)
                        selectedTab = 2
                    }
                )
                1 -> ObrasListScreen(
                    obras = obrasList,
                    isDetailed = isDetailedView,
                    onEditClick = { obra ->
                        viewModel.editObra(obra)
                        selectedTab = 2
                    },
                    onDeleteClick = { obra ->
                        viewModel.deleteObra(obra)
                        Toast.makeText(context, "Obra excluída com sucesso!", Toast.LENGTH_SHORT).show()
                    },
                    onAddNewClick = {
                        viewModel.clearForm()
                        selectedTab = 2
                    },
                    onPhotoClick = { photoName ->
                        zoomedPhoto = photoName
                    },
                    mockPhotos = mockPhotos
                )
                2 -> FormScreen(
                    viewModel = viewModel,
                    clientName = clientName,
                    clientAddress = clientAddress,
                    serviceType = serviceType,
                    startDate = startDate,
                    endDate = endDate,
                    status = status,
                    description = description,
                    selectedWorkers = selectedWorkers,
                    hasWaterTightnessTest = hasWaterTightnessTest,
                    testStartDate = testStartDate,
                    testEndDate = testEndDate,
                    testInitialVolume = testInitialVolume,
                    testFinalVolume = testFinalVolume,
                    isTestFinished = isTestFinished,
                    addedProducts = addedProducts,
                    hasPostConstruction = hasPostConstruction,
                    postConstructionNotes = postConstructionNotes,
                    photos = photos,
                    observations = observations,
                    editingId = editingId,
                    mockPhotos = mockPhotos,
                    onSaveClick = {
                        val saved = viewModel.saveContractor()
                        if (saved) {
                            Toast.makeText(context, "Dados salvos com sucesso!", Toast.LENGTH_LONG).show()
                            selectedTab = 1 // Navigate back to list on success
                        } else {
                            Toast.makeText(context, "Preencha Nome e Endereço do cliente!", Toast.LENGTH_LONG).show()
                        }
                    },
                    onCancelClick = {
                        viewModel.clearForm()
                        selectedTab = 1
                    },
                    onPhotoClick = { photoName ->
                        zoomedPhoto = photoName
                    }
                )
            }
        }
    }

    // Photo details modal (zoom) dialog
    if (zoomedPhoto != null) {
        val currentPhotoName = zoomedPhoto!!
        val isReal = currentPhotoName.startsWith("content://") || currentPhotoName.startsWith("file://") || currentPhotoName.startsWith("/")
        val matchingDesign = mockPhotos.firstOrNull { it.first == currentPhotoName } 
            ?: Pair(currentPhotoName, Brush.linearGradient(listOf(Color.DarkGray, Color.Gray)))

        Dialog(onDismissRequest = { zoomedPhoto = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Visualização Ampliada",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { zoomedPhoto = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar")
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))

                    // Large simulated image representation or real AsyncImage
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isReal) Color.Black else Color.LightGray),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isReal) {
                            AsyncImage(
                                model = currentPhotoName,
                                contentDescription = "Foto ampliada da obra",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(matchingDesign.second),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = matchingDesign.first,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                    Text(
                                        text = "Foto Registrada em Obra • Alta Definição",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { zoomedPhoto = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Fechar Detalhe")
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Sobre o Aplicativo v0.2",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "O EDF IMPER é o aplicativo oficial de controle de obras e monitoramento de testes de estanqueidade.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    
                    Text(
                        text = "Novidades da Versão 0.2:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    
                    val features = listOf(
                        "👷 *Aplicadores*: Sidnei, Nilton, Valdecir, Gabriel e Vanderlei fazem parte da equipe de aplicadores.",
                        "📈 *Materiais por Período*: Gráficos avançados divididos por período Geral, Semanal (últimos 28 dias) e Mensal.",
                        "👥 *Equipe de Aplicadores*: Atualização de terminologia de colaboradores para aplicadores nas telas.",
                        "⚡ *Entrada Direta*: Entrada de fluxo instantânea sem necessidade de login biométrico para maior rapidez.",
                        "📐 *Precisão de Medições*: Correção de vírgula decimal nos volumes de teste de estanqueidade."
                    )
                    
                    features.forEach { feature ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "• ",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val parts = feature.split("*")
                            if (parts.size >= 3) {
                                Text(
                                    text = buildAnnotatedString {
                                        append(parts[0])
                                        withStyle(
                                            style = SpanStyle(fontWeight = FontWeight.Bold)
                                        ) {
                                            append(parts[1])
                                        }
                                        append(parts[2])
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = feature,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    
                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    
                    Text(
                        text = "Desenvolvido para EDF IMPER • Controle & Estanqueidade",
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAboutDialog = false }
                ) {
                    Text("Entendido", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
    }
}

// ------ DASHBOARD SCREEN (TAB 0) ------
@Composable
fun DashboardScreen(
    materialSummary: List<MaterialMetric>,
    allObras: List<Obra>,
    startReminders: List<Obra>,
    testReminders: List<Obra>,
    onStartObraClick: (Obra) -> Unit,
    onFinishTestClick: (Obra) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Section Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Painel Técnico",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Acompanhamento geral de materiais e alertas críticos do dia.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Section: Reminders (Obras para iniciar / Testes para finalizar)
        item {
            Text(
                text = "Lembretes e Alertas Críticos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // Checklist reminders list inline
        if (startReminders.isEmpty() && testReminders.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Tudo em dia! Sem lembretes pendentes hoje.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(startReminders) { obra ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStartObraClick(obra) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.error, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Upcoming,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onError
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OBRA PARA INICIAR",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Cliente: ${obra.clientName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Início agendado: ${obra.startDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Editar",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        items(testReminders) { obra ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onFinishTestClick(obra) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.tertiary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TESTE DE ESTANQUEIDADE PARA FINALIZAR",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "Obra: ${obra.clientName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Período do teste: ${obra.testStartDate} até ${obra.testEndDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Editar",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        // Section: Materials Summary Charts
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    MaterialsSummaryWidget(materials = materialSummary, allObras = allObras)
                }
            }
        }
    }
}

data class MonthlyGroupMetric(val label: String, val total: Double, val details: List<MaterialMetric>, val sortVal: Int)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaterialsSummaryWidget(materials: List<MaterialMetric>, allObras: List<Obra>) {
    val colorScheme = MaterialTheme.colorScheme
    var selectedSubTab by remember { mutableStateOf(0) } // 0 = Geral, 1 = Semanal, 2 = Mensal

    // Helper functions to calculate days ago and format months
    fun calculateDaysAgoHelper(dateStr: String): Int {
        return try {
            val parts = dateStr.trim().split("/")
            if (parts.size == 3) {
                val d = parts[0].toIntOrNull() ?: return 999
                val m = parts[1].toIntOrNull() ?: return 999
                val y = parts[2].toIntOrNull() ?: return 999
                
                val cal = Calendar.getInstance().apply {
                    set(y, m - 1, d, 12, 0, 0)
                }
                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }
                val diffMs = today.timeInMillis - cal.timeInMillis
                (diffMs / (1000 * 60 * 60 * 24)).toInt()
            } else 999
        } catch (e: Exception) {
            999
        }
    }

    fun getMonthYearHelper(dateStr: String): Pair<String, Pair<Int, Int>>? {
        return try {
            val parts = dateStr.trim().split("/")
            if (parts.size == 3) {
                val month = parts[1].toIntOrNull() ?: return null
                val year = parts[2].toIntOrNull() ?: return null
                val monthLabels = listOf("", "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho", "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro")
                if (month in 1..12) {
                    Pair("${monthLabels[month]} de $year", Pair(month, year))
                } else null
            } else null
        } catch (e: Exception) {
            null
        }
    }

    // Process weekly groups (last 4 weeks)
    val weeklyGroups = remember(allObras) {
        listOf(
            Triple("Esta Semana (Últimos 7 dias)", 0, 7),
            Triple("Semana Anterior (8 a 14 dias)", 8, 14),
            Triple("Há 3 Semanas (15 a 21 dias)", 15, 21),
            Triple("Há 4 Semanas (22 a 28 dias)", 22, 28)
        ).map { (label, start, end) ->
            val detailMap = mutableMapOf<String, Double>()
            var total = 0.0
            allObras.forEach { obra ->
                val daysAgo = calculateDaysAgoHelper(obra.startDate)
                if (daysAgo in start..end) {
                    try {
                        val arr = JSONArray(obra.productsJson)
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val name = obj.getString("name").trim().lowercase().capitalize()
                            val qty = obj.getDouble("quantity")
                            detailMap[name] = (detailMap[name] ?: 0.0) + qty
                            total += qty
                        }
                    } catch (e: Exception) {}
                }
            }
            Triple(label, total, detailMap.entries.map { MaterialMetric(it.key, it.value) }.sortedByDescending { it.quantity })
        }
    }

    // Process monthly groups
    val monthlyGroups = remember(allObras) {
        val tempGroups = mutableMapOf<String, Pair<Pair<Int, Int>, MutableMap<String, Double>>>()
        allObras.forEach { obra ->
            val monthInfo = getMonthYearHelper(obra.startDate)
            if (monthInfo != null) {
                val (label, sortKey) = monthInfo
                val entry = tempGroups.getOrPut(label) { Pair(sortKey, mutableMapOf()) }
                try {
                    val arr = JSONArray(obra.productsJson)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val name = obj.getString("name").trim().lowercase().capitalize()
                        val qty = obj.getDouble("quantity")
                        entry.second[name] = (entry.second[name] ?: 0.0) + qty
                    }
                } catch (e: Exception) {}
            }
        }
        
        tempGroups.entries.map { entry ->
            val label = entry.key
            val sortKey = entry.value.first
            val detailMap = entry.value.second
            var total = 0.0
            val details = detailMap.entries.map {
                total += it.value
                MaterialMetric(it.key, it.value)
            }.sortedByDescending { it.quantity }
            
            val sortVal = sortKey.second * 100 + sortKey.first
            MonthlyGroupMetric(label, total, details, sortVal)
        }.sortedByDescending { it.sortVal }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.BarChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(
                text = "Resumo & Monitoramento de Materiais",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Sub tab options row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple("Geral", Icons.Default.Category,0),
                Triple("Semanal", Icons.Default.DateRange, 1),
                Triple("Mensal", Icons.Default.CalendarToday, 2)
            ).forEach { (title, icon, idx) ->
                val isSelected = selectedSubTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedSubTab = idx }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Tab Content
        when (selectedSubTab) {
            0 -> {
                // GENERAL ACCUMULATED
                if (materials.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Nenhum material acumulado cadastrado.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    val maxQty = remember(materials) { materials.maxOfOrNull { it.quantity } ?: 1.0 }
                    materials.forEachIndexed { index, material ->
                        val ratio = (material.quantity / maxQty).toFloat()
                        val animatedRatio = remember { Animatable(0f) }
                        LaunchedEffect(ratio) {
                            animatedRatio.animateTo(ratio, animationSpec = tween(800, easing = FastOutSlowInEasing))
                        }
                        
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(
                                                color = getBarColor(index, colorScheme),
                                                shape = CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = material.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${material.quantity} un",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val activeWidth = size.width * animatedRatio.value
                                    drawRoundRect(
                                        color = getBarColor(index, colorScheme),
                                        size = size.copy(width = activeWidth),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                // WEEKLY MONITORING
                val maxWeekQty = remember(weeklyGroups) { weeklyGroups.maxOfOrNull { it.second } ?: 1.0 }
                val hasWeeklyData = weeklyGroups.any { it.second > 0 }

                if (!hasWeeklyData) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nenhum consumo registrado nos últimos 28 dias.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    weeklyGroups.forEachIndexed { index, (label, totalQty, details) ->
                        val ratio = if (maxWeekQty > 0) (totalQty / maxWeekQty).toFloat() else 0f
                        val animatedRatio = remember { Animatable(0f) }
                        LaunchedEffect(ratio) {
                            animatedRatio.animateTo(ratio, animationSpec = tween(800, easing = FastOutSlowInEasing))
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${totalQty} un",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (totalQty > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val activeWidth = size.width * animatedRatio.value
                                    drawRoundRect(
                                        color = if (totalQty > 0) getBarColor(index, colorScheme) else Color.LightGray.copy(alpha = 0.5f),
                                        size = size.copy(width = activeWidth),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }
                            }

                            if (details.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Start,
                                    verticalArrangement = Arrangement.Top
                                ) {
                                    details.forEachIndexed { dIndex, m ->
                                        Row(
                                            modifier = Modifier.padding(end = 12.dp, top = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .background(getBarColor(dIndex, colorScheme), CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${m.name}: ${m.quantity} un",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
            2 -> {
                // MONTHLY MONITORING
                if (monthlyGroups.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nenhum consumo mensal registrado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val maxMonthQty = remember(monthlyGroups) { monthlyGroups.maxOfOrNull { it.total } ?: 1.0 }
                    monthlyGroups.forEachIndexed { index, group ->
                        val ratio = if (maxMonthQty > 0) (group.total / maxMonthQty).toFloat() else 0f
                        val animatedRatio = remember { Animatable(0f) }
                        LaunchedEffect(ratio) {
                            animatedRatio.animateTo(ratio, animationSpec = tween(800, easing = FastOutSlowInEasing))
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${group.total} un",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val activeWidth = size.width * animatedRatio.value
                                    drawRoundRect(
                                        color = getBarColor(index + 2, colorScheme),
                                        size = size.copy(width = activeWidth),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }
                            }

                            if (group.details.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Start,
                                    verticalArrangement = Arrangement.Top
                                ) {
                                    group.details.forEachIndexed { dIndex, m ->
                                        Row(
                                            modifier = Modifier.padding(end = 12.dp, top = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .background(getBarColor(dIndex, colorScheme), CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${m.name}: ${m.quantity} un",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}

fun getBarColor(index: Int, colorScheme: ColorScheme): Color {
    val list = listOf(
        colorScheme.primary,
        colorScheme.secondary,
        colorScheme.tertiary,
        Color(0xFF2196F3),
        Color(0xFF4CAF50),
        Color(0xFFFF9800),
        Color(0xFF9C27B0)
    )
    return list[index % list.size]
}


// ------ OBRAS LIST SCREEN (TAB 1) ------
@Composable
fun ObrasListScreen(
    obras: List<Obra>,
    isDetailed: Boolean,
    onEditClick: (Obra) -> Unit,
    onDeleteClick: (Obra) -> Unit,
    onAddNewClick: () -> Unit,
    onPhotoClick: (String) -> Unit,
    mockPhotos: List<Pair<String, Brush>>
) {
    if (obras.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Construction,
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Sem Obras Cadastradas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Comece criando uma nova ficha de controle de obra preenchendo as informações técnicas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onAddNewClick,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Cadastrar Primeira Obra")
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Stats summary row at top of list
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${obras.size} obras controladas",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Text(
                    text = if (isDetailed) "Modo: Grandes Detalhes" else "Modo: Miniaturas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(obras, key = { it.id }) { obra ->
                    if (isDetailed) {
                        ObraDetailCard(
                            obra = obra,
                            onEditClick = { onEditClick(obra) },
                            onDeleteClick = { onDeleteClick(obra) },
                            onPhotoClick = onPhotoClick,
                            mockPhotos = mockPhotos
                        )
                    } else {
                        ObraMiniatureCard(
                            obra = obra,
                            onEditClick = { onEditClick(obra) },
                            onDeleteClick = { onDeleteClick(obra) }
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(64.dp))
                }
            }
        }
    }
}

// Compact row view matching 'Miniatura' preference
@Composable
fun ObraMiniatureCard(
    obra: Obra,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Service type graphic icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = getStatusColor(obra.status).copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (obra.serviceType.lowercase()) {
                        "impermeabilização" -> Icons.Default.WaterDrop
                        "reparo" -> Icons.Default.Handyman
                        else -> Icons.Default.Search
                    },
                    contentDescription = null,
                    tint = getStatusColor(obra.status),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = obra.clientName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(
                                color = getStatusColor(obra.status).copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = obra.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = getStatusColor(obra.status),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = obra.serviceType,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = " • ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${obra.startDate} a ${obra.endDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick action icons
            Row {
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Deletar",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// Extensive detailed view card matching 'Grandes detalhes' preference
@Composable
fun ObraDetailCard(
    obra: Obra,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onPhotoClick: (String) -> Unit,
    mockPhotos: List<Pair<String, Brush>>
) {
    val context = LocalContext.current
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row: Client Name and Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CLIENTE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = obra.clientName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                // Status Badge
                Box(
                    modifier = Modifier
                        .background(
                            color = getStatusColor(obra.status).copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .border(1.dp, getStatusColor(obra.status).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = obra.status.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = getStatusColor(obra.status),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Address Row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = obra.clientAddress,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            // Body breakdown: Service description, Executed by
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TIPO DE SERVIÇO",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = obra.serviceType,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PERÍODO",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${obra.startDate} - ${obra.endDate}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column {
                Text(
                    text = "ÁREAS / DESCRIÇÃO",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (obra.description.isBlank()) "Sem descrição de área cadastrada." else obra.description,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Worker / Executed by block
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Engineering,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Executado por: ",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (obra.executedBy.isBlank()) "Nenhum aplicador designado" else obra.executedBy,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Water Tightness Test results details block
            if (obra.hasWaterTightnessTest) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.WaterDrop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Teste de Estanqueidade",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (obra.isTestFinished) Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (obra.isTestFinished) "FINALIZADO" else "EM ANDAMENTO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (obra.isTestFinished) Color(0xFF2E7D32) else Color(0xFFEF6C00),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))

                        // Compute volume results
                        val days = calculateDaysBetween(obra.testStartDate, obra.testEndDate)
                        val totalLoss = obra.testInitialVolume - obra.testFinalVolume
                        val averageLoss = if (days > 0) totalLoss / days else totalLoss
                        val isRisk = averageLoss > 0.5

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Volume Inicial", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${obra.testInitialVolume} mm", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Volume Final", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${obra.testFinalVolume} mm", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Período (Dias)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$days dias", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Fórmula: (${String.format("%.1f", obra.testInitialVolume)}mm - ${String.format("%.1f", obra.testFinalVolume)}mm) ÷ $days dias = ${String.format("%.2f", averageLoss)} mm/dia",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Média Diária: ",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = String.format("%.2f mm/dia", averageLoss),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRisk) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                                )
                            }

                            // Verdict
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (isRisk) MaterialTheme.colorScheme.errorContainer else Color(0xFFE8F5E9),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isRisk) "⚠️ RISCO DETECTADO" else "✅ TESTE OK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isRisk) MaterialTheme.colorScheme.error else Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Products list preview
            val prodList = remember(obra.productsJson) {
                val list = mutableListOf<ProductItem>()
                try {
                    val arr = JSONArray(obra.productsJson)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        list.add(ProductItem(obj.getString("name"), obj.getDouble("quantity")))
                    }
                } catch (_: Exception) {}
                list
            }

            if (prodList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "PRODUTOS UTILIZADOS OBRIGATÓRIOS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Row container of elegant product tags
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    prodList.forEach { prod ->
                        Box(
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${prod.name} (${prod.quantity} un)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Post construction details
            if (obra.hasPostConstruction) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AssignmentTurnedIn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Acompanhamento Pós-Obra Ativado",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (obra.postConstructionNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = obra.postConstructionNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // General note at end if present
            if (obra.observations.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(10.dp)
                ) {
                    Text(
                        text = "OBSERVAÇÕES ADICIONAIS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = obra.observations,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Attached Photos Gallery
            val savedPhotos = remember(obra.photosJson) {
                val list = mutableListOf<String>()
                try {
                    val arr = JSONArray(obra.photosJson)
                    for (i in 0 until arr.length()) {
                        list.add(arr.getString(i))
                    }
                } catch (_: Exception) {}
                list
            }

            if (savedPhotos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "REGISTROS FOTOGRÁFICOS DA OBRA (CLIQUE PARA AMPLIAR)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    savedPhotos.forEach { photoUri ->
                        val isReal = photoUri.startsWith("content://") || photoUri.startsWith("file://") || photoUri.startsWith("/")
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onPhotoClick(photoUri) }
                        ) {
                            if (isReal) {
                                AsyncImage(
                                    model = photoUri,
                                    contentDescription = "Foto registrada",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                val matchingDesign = mockPhotos.firstOrNull { it.first == photoUri }
                                    ?: Pair(photoUri, Brush.linearGradient(listOf(Color.DarkGray, Color.Gray)))
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(matchingDesign.second)
                                )
                            }
                        }
                    }
                }
            }

            // WhatsApp trigger for Completed Obras with OK Test
            val days = calculateDaysBetween(obra.testStartDate, obra.testEndDate)
            val totalLoss = obra.testInitialVolume - obra.testFinalVolume
            val averageLoss = if (days > 0) totalLoss / days else totalLoss
            val isTestOk = averageLoss <= 0.5 && obra.hasWaterTightnessTest
            val isConcluida = obra.status.equals("Concluída", ignoreCase = true) || obra.status.equals("Concluido", ignoreCase = true)

            if (isConcluida && isTestOk) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        val execName = if (obra.executedBy.isBlank()) "Sidnei / Nilton" else obra.executedBy
                        val msg = """
                            *EDF IMPER - RELATÓRIO DE MONITORAMENTO*
                            
                            🏁 *OBRA CONCLUÍDA & TESTE OK!*
                            
                            👷 *Aplicadores*: $execName
                            🏢 *Cliente*: ${obra.clientName}
                            📍 *Endereço*: ${obra.clientAddress}
                            🛠️ *Serviço Realizado*: ${obra.serviceType}
                            📅 *Período de Execução*: ${obra.startDate} a ${obra.endDate}
                            
                            💧 *RESULTADO DO TESTE DE ESTANQUEIDADE*:
                            ✅ *Status*: TESTE OK (Média de ${String.format("%.2f", averageLoss)} mm/dia)
                            📏 *Volume*: Inicial: ${obra.testInitialVolume} mm | Final: ${obra.testFinalVolume} mm
                            ⏱️ *Período de Teste*: $days dias
                            
                            _Relatório técnico validado e finalizado por EDF IMPER._
                        """.trimIndent()
                        
                        sendWhatsAppMessage(context, "19997421880", msg)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF25D366),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = "Enviar WhatsApp",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Enviar WhatsApp Conclusão (19 997421880)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(8.dp))

            // Action footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDeleteClick,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Excluir")
                }
                
                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalButton(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar Ficha")
                }
            }
        }
    }
}

// FlowRow wrapper definition for flexible wrap items in Android
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = { content() }
    )
}

fun getStatusColor(status: String): Color {
    return when (status.lowercase()) {
        "concluída" -> Color(0xFF2E7D32) // Green
        "concluido" -> Color(0xFF2E7D32) // Green fallback
        "iniciada" -> Color(0xFF2D9CDB) // Blue
        "em andamento" -> Color(0xFFF2994A) // Amber
        "cancelada" -> Color(0xFFEB5757) // Red
        "aguardando" -> Color(0xFF9B51E0) // Purple
        "pausada" -> Color(0xFF828282) // Grey
        else -> Color(0xFF1E88E5)
    }
}


// ------ FORM SCREEN (TAB 2): SEQUENCE REGISTER ------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormScreen(
    viewModel: ObraViewModel,
    clientName: String,
    clientAddress: String,
    serviceType: String,
    startDate: String,
    endDate: String,
    status: String,
    description: String,
    selectedWorkers: Set<String>,
    hasWaterTightnessTest: Boolean,
    testStartDate: String,
    testEndDate: String,
    testInitialVolume: String,
    testFinalVolume: String,
    isTestFinished: Boolean,
    addedProducts: List<ProductItem>,
    hasPostConstruction: Boolean,
    postConstructionNotes: String,
    photos: List<String>,
    observations: String,
    editingId: Int?,
    mockPhotos: List<Pair<String, Brush>>,
    onSaveClick: () -> Unit,
    onCancelClick: () -> Unit,
    onPhotoClick: (String) -> Unit
) {
    val context = LocalContext.current
    var productInputName by remember { mutableStateOf("") }
    var productInputQty by remember { mutableStateOf("") }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val localUri = copyUriToInternalStorage(context, it)
            if (localUri != null) {
                viewModel.addPhoto(localUri.toString())
                Toast.makeText(context, "Foto adicionada da galeria!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Erro ao processar imagem.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var tempPhotoFile by remember { mutableStateOf<File?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            tempPhotoFile?.let { file ->
                val uri = Uri.fromFile(file)
                val localUri = copyUriToInternalStorage(context, uri)
                if (localUri != null) {
                    viewModel.addPhoto(localUri.toString())
                    Toast.makeText(context, "Foto da câmera salva!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Erro ao salvar foto.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val workersList = listOf("Sidnei", "Nilton", "Valdecir", "Gabriel", "Vanderlei")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section title
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (editingId == null) Icons.Default.AddHomeWork else Icons.Default.EditCalendar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (editingId == null) "Nova Ficha de Controle" else "Editando Ficha de Controle",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "Preencha a sequência técnica de controle de obra abaixo:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Divider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        // 1. Nome do Cliente
        item {
            OutlinedTextField(
                value = clientName,
                onValueChange = { viewModel.clientName.value = it },
                label = { Text("Nome do Cliente *") },
                placeholder = { Text("Insira o nome completo do cliente") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        // 2. Endereço do Cliente
        item {
            OutlinedTextField(
                value = clientAddress,
                onValueChange = { viewModel.clientAddress.value = it },
                label = { Text("Endereço do Cliente *") },
                placeholder = { Text("Logradouro, Bairro, Cidade") },
                leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        // 3. Tipo de Serviço (Dropdown selection)
        item {
            Text(
                text = "Tipo de Serviço:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val services = listOf("Impermeabilização", "Reparo", "Análise")
                services.forEach { service ->
                    val isSelected = serviceType.equals(service, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.serviceType.value = service },
                        label = { Text(service) },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Datas (Início e Final)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            showDatePicker(context, startDate) { viewModel.startDate.value = it }
                        }
                ) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = {},
                        enabled = false,
                        label = { Text("Data de Início") },
                        placeholder = { Text("Clique para abrir") },
                        leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            showDatePicker(context, endDate) { viewModel.endDate.value = it }
                        }
                ) {
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = {},
                        enabled = false,
                        label = { Text("Data Final") },
                        placeholder = { Text("Clique para abrir") },
                        leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        }

        // 5. Status da Obra: em andamento iniciada cancelada aguardando pausada
        item {
            Text(
                text = "Status da Obra:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val statuses = listOf("Iniciada", "Em andamento", "Pausada", "Aguardando", "Concluída", "Cancelada")
                statuses.forEach { itemStatus ->
                    val isSelected = status.equals(itemStatus, ignoreCase = true)
                    val activeColor = getStatusColor(itemStatus)
                    
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.status.value = itemStatus },
                        label = { Text(itemStatus) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = activeColor.copy(alpha = 0.2f),
                            selectedLabelColor = activeColor,
                            selectedLeadingIconColor = activeColor
                        ),
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Circle, contentDescription = null, modifier = Modifier.size(10.dp)) }
                        } else null
                    )
                }
            }
        }

        // 6. Campo para Descrição (quais tipos de áreas)
        item {
            OutlinedTextField(
                value = description,
                onValueChange = { viewModel.description.value = it },
                label = { Text("Descrição (Quais tipos de áreas)") },
                placeholder = { Text("Ex: Cobertura, Laje da caixa d'água, Sacada lateral, Banheiros, Floreira interna.") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        // 7. Obra executada por quem: Nilton Valdecir Geovane Sidney ou Giovani
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Aplicador(es) encarregado(s):",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Selecione todos os responsáveis envolvidos nesta execução:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    workersList.forEach { worker ->
                        val isChecked = selectedWorkers.contains(worker)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleWorker(worker) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { viewModel.toggleWorker(worker) }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = worker,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // 8. Opção de Teste de Estanqueidade
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (hasWaterTightnessTest) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f) 
                    else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, if (hasWaterTightnessTest) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Teste de Estanqueidade",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Switch(
                            checked = hasWaterTightnessTest,
                            onCheckedChange = { viewModel.hasWaterTightnessTest.value = it }
                        )
                    }

                    AnimatedVisibility(visible = hasWaterTightnessTest) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            
                            // Test Start/End Dates
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            showDatePicker(context, testStartDate) { viewModel.testStartDate.value = it }
                                        }
                                ) {
                                    OutlinedTextField(
                                        value = testStartDate,
                                        onValueChange = {},
                                        enabled = false,
                                        label = { Text("Início Teste") },
                                        placeholder = { Text("dd/mm/aaaa") },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            showDatePicker(context, testEndDate) { viewModel.testEndDate.value = it }
                                        }
                                ) {
                                    OutlinedTextField(
                                        value = testEndDate,
                                        onValueChange = {},
                                        enabled = false,
                                        label = { Text("Fim Teste") },
                                        placeholder = { Text("dd/mm/aaaa") },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }

                            // Test Initial/Final Volumes
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = testInitialVolume,
                                    onValueChange = { viewModel.testInitialVolume.value = it },
                                    label = { Text("Volume Inicial (mm)") },
                                    placeholder = { Text("0.0") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                )

                                OutlinedTextField(
                                    value = testFinalVolume,
                                    onValueChange = { viewModel.testFinalVolume.value = it },
                                    label = { Text("Volume Final (mm)") },
                                    placeholder = { Text("0.0") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }

                            // CALCULATIONS LIVE PREVIEW PANEL
                            val initVol = testInitialVolume.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val finVol = testFinalVolume.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val days = calculateDaysBetween(testStartDate, testEndDate)
                            val totalLoss = initVol - finVol
                            val avgVal = if (days > 0) totalLoss / days else totalLoss
                            val isRisk = avgVal > 0.5

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isRisk) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f) 
                                    else Color(0xFFE8F5E9)
                                ),
                                border = BorderStroke(1.dp, if (isRisk) MaterialTheme.colorScheme.error else Color(0xFF81C784))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Painel de Cálculos do Teste",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isRisk) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Resultado Médio: ${String.format("%.3f", avgVal)} mm/dia (Duração: $days dias)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Fórmula: (${String.format("%.1f", initVol)}mm - ${String.format("%.1f", finVol)}mm) ÷ $days dias = ${String.format("%.3f", avgVal)} mm/dia",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isRisk) "⚠️ ALERTA DE RISCO: O volume de perda é maior que 0,5 mm." 
                                        else "✅ TESTE OK: Média menor ou igual a 0,5 mm (limite aceitável).",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isRisk) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                                    )
                                }
                            }

                            // Botão teste finalizado ou não
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "O Teste de Estanqueidade foi finalizado?",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isTestFinished) "SIM" else "NÃO",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isTestFinished) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                    Switch(
                                        checked = isTestFinished,
                                        onCheckedChange = { viewModel.isTestFinished.value = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 9. Opções de Adicionar Produtos: nome do produto e quantidade e botão de adicionar
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Adicionar Produtos Utilizados:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = productInputName,
                            onValueChange = { productInputName = it },
                            label = { Text("Nome do Produto") },
                            placeholder = { Text("Ex: Manta Cimentícia") },
                            modifier = Modifier.weight(1.5f),
                            shape = RoundedCornerShape(8.dp)
                        )

                        OutlinedTextField(
                            value = productInputQty,
                            onValueChange = { productInputQty = it },
                            label = { Text("Qtd (uni)") },
                            placeholder = { Text("0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        )

                        Button(
                            onClick = {
                                val name = productInputName.trim()
                                val qty = productInputQty.replace(",", ".").toDoubleOrNull() ?: 0.0
                                if (name.isNotBlank() && qty > 0.0) {
                                    viewModel.addProduct(name, qty)
                                    productInputName = ""
                                    productInputQty = ""
                                } else {
                                    Toast.makeText(context, "Nome e quantidade válidos necessários!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Adicionar Produto")
                        }
                    }

                    if (addedProducts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Materiais Adicionados:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        addedProducts.forEachIndexed { idx, curProd ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                        .background(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                    .padding(vertical = 4.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${curProd.name} • ${curProd.quantity} unidades",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                IconButton(
                                    onClick = { viewModel.removeProduct(idx) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Limpar",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 10. Botão Pós-Obra Sim ou Não. Se Sim, campo de observação
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AssignmentTurnedIn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Acompanhamento Pós-Obra?",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (hasPostConstruction) "SIM" else "NÃO",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (hasPostConstruction) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Switch(
                                checked = hasPostConstruction,
                                onCheckedChange = { viewModel.hasPostConstruction.value = it }
                            )
                        }
                    }

                    AnimatedVisibility(visible = hasPostConstruction) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            OutlinedTextField(
                                value = postConstructionNotes,
                                onValueChange = { viewModel.postConstructionNotes.value = it },
                                label = { Text("Observações de Pós-Obra") },
                                placeholder = { Text("Insira o retorno técnico da pós-inspeção...") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 11. Adicionar campo para adicionar fotos com a opção de clicar na foto para ampliar acrescentar botão adicionar mais fotos
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Anexos Fotográficos da Obra:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Registre fotos técnicas. Clique na foto abaixo para ampliá-la.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (photos.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nenhuma foto anexada",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        // Horizontal list of added photos
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            photos.forEachIndexed { i, photoName ->
                                val design = mockPhotos.firstOrNull { it.first == photoName }
                                    ?: Pair(photoName, Brush.linearGradient(listOf(Color.DarkGray, Color.Gray)))
                                val isReal = photoName.startsWith("content://") || photoName.startsWith("file://") || photoName.startsWith("/")
                                
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onPhotoClick(photoName) }
                                ) {
                                    if (isReal) {
                                        AsyncImage(
                                            model = photoName,
                                            contentDescription = "Foto da obra",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(design.second)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Text(
                                            text = if (isReal) "Foto ${i + 1}" else (design.first.take(12) + "..."),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }

                                    // Delete photo mini button
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(2.dp),
                                        contentAlignment = Alignment.TopEnd
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                                .clickable { viewModel.removePhoto(i) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remover",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Buttons to generate simulated mock photos or capture via camera/gallery
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                try {
                                    val tempFile = createTempImageFile(context)
                                    tempPhotoFile = tempFile
                                    val authority = "${context.packageName}.fileprovider"
                                    val fileProviderUri = FileProvider.getUriForFile(
                                        context,
                                        authority,
                                        tempFile
                                    )
                                    cameraLauncher.launch(fileProviderUri)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Erro ao abrir câmera: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text("Tirar Foto")
                        }

                        FilledTonalButton(
                            onClick = {
                                try {
                                    galleryLauncher.launch("image/*")
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Erro ao abrir galeria: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text("Galeria")
                        }
                    }
                }
            }
        }

        // 12. Campo de Observação no final
        item {
            OutlinedTextField(
                value = observations,
                onValueChange = { viewModel.observations.value = it },
                label = { Text("Observações Internas (Final)") },
                placeholder = { Text("Insira detalhes, notas extras de vistoria ou avisos finais...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        // 13. Opção de Salvar os Dados Cadastrados / Cancelar
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancelClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Cancelar / Limpar")
                }

                Button(
                    onClick = onSaveClick,
                    modifier = Modifier.weight(1.5f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Salvar",
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    Text(if (editingId == null) "Salvar Dados" else "Atualizar Ficha")
                }
            }
        }
    }
}

// Inline system date dialog helper function for supreme reliability
fun showDatePicker(context: Context, initialDate: String, onDateSelected: (String) -> Unit) {
    val calendar = Calendar.getInstance()
    if (initialDate.isNotBlank()) {
        try {
            val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = format.parse(initialDate)
            if (date != null) {
                calendar.time = date
            }
        } catch (_: Exception) {}
    }
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH)
    val day = calendar.get(Calendar.DAY_OF_MONTH)

    android.app.DatePickerDialog(context, { _, y, m, d ->
        val formattedDate = String.format("%02d/%02d/%04d", d, m + 1, y)
        onDateSelected(formattedDate)
    }, year, month, day).show()
}
