package com.illareklab.demodata.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Tab
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.illareklab.demodata.DemoDataApp
import com.illareklab.demodata.data.remote.NetworkConstants
import com.illareklab.demodata.data.local.FileStorageManager
import com.illareklab.demodata.data.local.entity.AudioEntity
import com.illareklab.demodata.data.local.entity.GpsGoogleEntity
import com.illareklab.demodata.data.local.entity.GpsSensorsEntity
import com.illareklab.demodata.data.local.entity.MediaEntity
import com.illareklab.demodata.data.local.entity.MediaType
import com.illareklab.demodata.ui.viewmodel.GpsViewModel
import com.illareklab.demodata.ui.viewmodel.SessionViewModel
import com.illareklab.demodata.ui.viewmodel.SyncViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Date
import java.util.Locale
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import android.provider.Settings
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Notifications

private sealed class ProfileViewState {
    object Menu : ProfileViewState()
    object MyProfile : ProfileViewState()
    object LocalRecords : ProfileViewState()
    object AllRecords : ProfileViewState()
    object Sync : ProfileViewState()
    object Notifications : ProfileViewState()
    object ApiSettings : ProfileViewState()
}
private enum class RecordsSource(
    val label: String
) {
    LOCAL("Local"),
    REMOTE("Cloud"),
    ALL("Todo")
}

private enum class RecordCategory(
    val label: String
) {
    ALL("Todos"),
    GNSS("GNSS"),
    PHOTOS("Fotos"),
    VIDEOS("Videos"),
    AUDIOS("Audios")
}

data class OpcionPerfil(
    val id: Int,
    val titulo: String,
    val descripcion: String,
    val icono: ImageVector
)

@Composable
fun ProfileScreen(
    sessionVm: SessionViewModel,
    gpsViewModel: GpsViewModel,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as DemoDataApp

    var viewState by remember {
        mutableStateOf<ProfileViewState>(ProfileViewState.Menu)
    }

    val username by sessionVm.username.collectAsStateWithLifecycle()
    val googlePoints by gpsViewModel.googlePoints.collectAsStateWithLifecycle()
    val sensorsPoints by gpsViewModel.sensorsPoints.collectAsStateWithLifecycle()

    val mediaItems by app.mediaRepository.allMedia.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )

    val audioItems by app.audioRepository.allAudios.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )

    when (viewState) {
        is ProfileViewState.Menu -> ProfileMenu(
            username = username ?: "Estudiante San Marcos",
            onNavigateToProfile = {
                viewState = ProfileViewState.MyProfile
            },
            onNavigateToLocalRecords = {
                viewState = ProfileViewState.LocalRecords
            },
            onNavigateToAllRecords = {
                viewState = ProfileViewState.AllRecords
            },
            onNavigateToSync = {
                viewState = ProfileViewState.Sync
            },
            onNavigateToNotifications = {
                viewState = ProfileViewState.Notifications
            },
            onNavigateToApiSettings = {
                viewState = ProfileViewState.ApiSettings
            },
            onLogoutClick = onLogout
        )

        is ProfileViewState.MyProfile -> MyProfileScreen(
            sessionVm = sessionVm,
            username = username ?: "N/A",
            onBack = {
                viewState = ProfileViewState.Menu
            }
        )

        is ProfileViewState.LocalRecords -> RecordsExplorerScreen(
            googlePoints = googlePoints,
            sensorsPoints = sensorsPoints,
            mediaItems = mediaItems,
            audioItems = audioItems,
            fileStorage = app.fileStorage,
            initialSource = RecordsSource.LOCAL,
            onBack = {
                viewState = ProfileViewState.Menu
            }
        )

        is ProfileViewState.AllRecords -> RecordsExplorerScreen(
            googlePoints = googlePoints,
            sensorsPoints = sensorsPoints,
            mediaItems = mediaItems,
            audioItems = audioItems,
            fileStorage = app.fileStorage,
            initialSource = RecordsSource.ALL,
            onBack = {
                viewState = ProfileViewState.Menu
            }
        )

        is ProfileViewState.Sync -> ProfileChildScreen(
            onBack = {
                viewState = ProfileViewState.Menu
            }
        ) {
            SyncScreen()
        }

        is ProfileViewState.Notifications -> ProfileChildScreen(
            onBack = {
                viewState = ProfileViewState.Menu
            }
        ) {
            NotificationsScreen()
        }

        is ProfileViewState.ApiSettings -> ApiSettingsScreen(
            sessionVm = sessionVm,
            onBack = {
                viewState = ProfileViewState.Menu
            }
        )
    }
}

@Composable
private fun ProfileMenu(
    username: String,
    onNavigateToProfile: () -> Unit,
    onNavigateToLocalRecords: () -> Unit,
    onNavigateToAllRecords: () -> Unit,
    onNavigateToSync: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToApiSettings: () -> Unit,
    onLogoutClick: () -> Unit
) {
    var mostrarDialogo by remember {
        mutableStateOf(false)
    }

    val opciones = remember {
        listOf(
            OpcionPerfil(
                id = 1,
                titulo = "Mis datos",
                descripcion = "Información del estudiante y dispositivo",
                icono = Icons.Default.Person
            ),
            OpcionPerfil(
                id = 2,
                titulo = "Registros locales",
                descripcion = "GNSS, multimedia y audios guardados en el dispositivo",
                icono = Icons.Default.Receipt
            ),
            OpcionPerfil(
                id = 3,
                titulo = "Explorador local / nube",
                descripcion = "Comparar registros locales y registros reales en la nube",
                icono = Icons.Default.CloudUpload
            ),
            OpcionPerfil(
                id = 4,
                titulo = "Sincronización",
                descripcion = "Inventario local y sincronización con la nube",
                icono = Icons.Default.CloudUpload
            ),
            OpcionPerfil(
                id = 5,
                titulo = "Notificaciones",
                descripcion = "Programar y cancelar alertas locales",
                icono = Icons.Default.Notifications
            ),
            OpcionPerfil(
                id = 6,
                titulo = "Configuración API",
                descripcion = "Editar el project slug usado por Retrofit",
                icono = Icons.Default.Settings
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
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
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = username,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Text(
                        text = "9no Ciclo — UNMSM",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        opciones.forEach { opcion ->
            Card(
                onClick = {
                    when (opcion.id) {
                        1 -> onNavigateToProfile()
                        2 -> onNavigateToLocalRecords()
                        3 -> onNavigateToAllRecords()
                        4 -> onNavigateToSync()
                        5 -> onNavigateToNotifications()
                        6 -> onNavigateToApiSettings()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                ListItem(
                    headlineContent = {
                        Text(
                            text = opcion.titulo,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    supportingContent = {
                        Text(opcion.descripcion)
                    },
                    leadingContent = {
                        Icon(
                            imageVector = opcion.icono,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                mostrarDialogo = true
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = null
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text("Cerrar sesión")
        }

        Spacer(modifier = Modifier.height(32.dp))
    }

    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = {
                mostrarDialogo = false
            },
            title = {
                Text("¿Confirmar cierre de sesión?")
            },
            text = {
                Text("Tus preferencias visuales del dispositivo se conservarán.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarDialogo = false
                        onLogoutClick()
                    }
                ) {
                    Text(
                        text = "Sí, cerrar",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mostrarDialogo = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ProfileChildScreen(
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Regresar"
                )
            }

            Text(
                text = "Volver al perfil",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            content()
        }
    }
}

@Composable
private fun MyProfileScreen(
    sessionVm: SessionViewModel,
    username: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isDarkModePref by sessionVm.isDarkMode.collectAsStateWithLifecycle()
    val userId by sessionVm.userId.collectAsStateWithLifecycle()
    val isDark = isDarkModePref ?: isSystemInDarkTheme()

    val androidId = remember {
        Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "unknown_device"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Regresar"
                )
            }

            Text(
                text = "Mis Datos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        ProfileMetadataItem("Nombre de Usuario", username)
        ProfileMetadataItem(
            "User ID (UUID)",
            userId ?: "Cargando..."
        )
        ProfileMetadataItem("Android ID", androidId)
        ProfileMetadataItem("Rol de Acceso", "Estudiante / Evaluador")
        ProfileMetadataItem("Directorio Local Interno", context.filesDir.absolutePath)
        ProfileMetadataItem("Fabricante del Equipo", Build.MANUFACTURER.uppercase())
        ProfileMetadataItem("Modelo del Dispositivo", Build.MODEL)
        ProfileMetadataItem(
            "Versión de Android",
            "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            ListItem(
                headlineContent = {
                    Text(
                        text = "Modo oscuro",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                supportingContent = {
                    Text("Forzar aspecto visual nocturno")
                },
                trailingContent = {
                    Switch(
                        checked = isDark,
                        onCheckedChange = {
                            sessionVm.setDarkMode(it)
                        }
                    )
                },
                colors = ListItemDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    }
}

@Composable
private fun ApiSettingsScreen(
    sessionVm: SessionViewModel,
    onBack: () -> Unit
) {
    val projectSlug by sessionVm.projectSlug.collectAsStateWithLifecycle()

    var slugInput by remember(projectSlug) {
        mutableStateOf(projectSlug)
    }

    var message by remember {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Regresar"
                )
            }

            Text(
                text = "Configuración API",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "Define el project slug que se usará en las llamadas Retrofit.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = slugInput,
            onValueChange = {
                slugInput = it
                message = ""
            },
            label = {
                Text("Project slug")
            },
            supportingText = {
                Text("Valor por defecto: ${NetworkConstants.DEFAULT_PROJECT_SLUG}")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                sessionVm.setProjectSlug(slugInput)
                message = "Project slug guardado correctamente."
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar project slug")
        }

        OutlinedButton(
            onClick = {
                slugInput = NetworkConstants.DEFAULT_PROJECT_SLUG
                sessionVm.setProjectSlug(NetworkConstants.DEFAULT_PROJECT_SLUG)
                message = "Project slug restaurado al valor por defecto."
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Restaurar valor por defecto")
        }

        if (message.isNotBlank()) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp)
        )

        ProfileMetadataItem(
            label = "Project slug activo",
            value = projectSlug
        )

        ProfileMetadataItem(
            label = "Base URL",
            value = "https://platform-api.kankunapaq.com/"
        )
    }
}

private sealed class ActivityItem {
    abstract val timestamp: Long
    abstract val label: String
    abstract val icon: ImageVector
    abstract val key: String
    abstract val isRemote: Boolean

    data class GpsGoogle(
        val data: GpsGoogleEntity
    ) : ActivityItem() {
        override val timestamp: Long = data.timestamp
        override val label: String = "GNSS Google FLP"
        override val icon: ImageVector = Icons.Default.LocationOn
        override val key: String = "local-google-${data.id}"
        override val isRemote: Boolean = false
    }

    data class GpsSensors(
        val data: GpsSensorsEntity
    ) : ActivityItem() {
        override val timestamp: Long = data.timestamp
        override val label: String = "GNSS Sensor HW"
        override val icon: ImageVector = Icons.Default.LocationOn
        override val key: String = "local-sensor-${data.id}"
        override val isRemote: Boolean = false
    }

    data class Media(
        val data: MediaEntity
    ) : ActivityItem() {
        override val timestamp: Long = data.timestamp
        override val label: String = data.type
        override val icon: ImageVector =
            if (data.type == MediaType.PHOTO.name) {
                Icons.Default.PhotoCamera
            } else {
                Icons.Default.Videocam
            }
        override val key: String = "local-media-${data.id}"
        override val isRemote: Boolean = false
    }

    data class Audio(
        val data: AudioEntity
    ) : ActivityItem() {
        override val timestamp: Long = data.timestamp
        override val label: String = "Audio"
        override val icon: ImageVector = Icons.Default.AudioFile
        override val key: String = "local-audio-${data.id}"
        override val isRemote: Boolean = false
    }

    data class RemoteSample(
        override val timestamp: Long,
        override val label: String,
        override val icon: ImageVector,
        override val key: String,
        val category: RecordCategory,
        val detail: String
    ) : ActivityItem() {
        override val isRemote: Boolean = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordsExplorerScreen(
    googlePoints: List<GpsGoogleEntity>,
    sensorsPoints: List<GpsSensorsEntity>,
    mediaItems: List<MediaEntity>,
    audioItems: List<AudioEntity>,
    fileStorage: FileStorageManager,
    initialSource: RecordsSource,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val app = context.applicationContext as DemoDataApp

    val syncVm: SyncViewModel = viewModel(
        factory = SyncViewModel.Factory(
            gpsRepository = app.gpsRepository,
            mediaRepository = app.mediaRepository,
            audioRepository = app.audioRepository,
            sessionManager = app.sessionManager
        )
    )

    val cloudRecords by
    syncVm.cloudRecords.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        syncVm.refreshCloudData()
    }

    val localItems = remember(
        googlePoints,
        sensorsPoints,
        mediaItems,
        audioItems
    ) {
        buildList {
            addAll(googlePoints.map { ActivityItem.GpsGoogle(it) })
            addAll(sensorsPoints.map { ActivityItem.GpsSensors(it) })
            addAll(mediaItems.map { ActivityItem.Media(it) })
            addAll(audioItems.map { ActivityItem.Audio(it) })
        }.sortedByDescending {
            it.timestamp
        }
    }

    val remoteItems = remember(cloudRecords) {
        cloudRecords
            .map { record ->
                val timestamp = runCatching {
                    Instant
                        .parse(record.recordedAt)
                        .toEpochMilli()
                }.getOrDefault(0L)

                val label = when (record.eventType) {
                    "gps_google" -> "GNSS Google FLP"
                    "gps_sensors" -> "GNSS Sensor HW"
                    else -> "GNSS remoto"
                }

                val detail = buildString {
                    appendLine("ID remoto: ${record.id}")
                    appendLine(
                        "Tipo: ${record.eventType ?: "GPS"}"
                    )
                    appendLine(
                        "Latitud: ${record.latitude}"
                    )
                    appendLine(
                        "Longitud: ${record.longitude}"
                    )

                    record.altitude?.let {
                        appendLine("Altitud: $it m")
                    }

                    record.accuracy?.let {
                        appendLine("Precisión: ±$it m")
                    }

                    record.speed?.let {
                        appendLine("Velocidad: $it m/s")
                    }

                    append(
                        "Registrado: ${record.recordedAt}"
                    )
                }

                ActivityItem.RemoteSample(
                    timestamp = timestamp,
                    label = label,
                    icon = Icons.Default.LocationOn,
                    key = "remote-geo-${record.id}",
                    category = RecordCategory.GNSS,
                    detail = detail
                )
            }
            .sortedByDescending {
                it.timestamp
            }
    }

    var sourceFilter by remember(initialSource) {
        mutableStateOf(initialSource)
    }

    var selectedCategory by remember {
        mutableStateOf(RecordCategory.ALL)
    }

    var detailItem by remember {
        mutableStateOf<ActivityItem?>(null)
    }

    val sourceOptions = RecordsSource.entries
    val categoryOptions = RecordCategory.entries

    val sourceItems = remember(
        localItems,
        remoteItems,
        sourceFilter
    ) {
        when (sourceFilter) {
            RecordsSource.LOCAL -> localItems
            RecordsSource.REMOTE -> remoteItems
            RecordsSource.ALL -> localItems + remoteItems
        }.sortedByDescending {
            it.timestamp
        }
    }

    val filteredItems = remember(
        sourceItems,
        selectedCategory
    ) {
        if (selectedCategory == RecordCategory.ALL) {
            sourceItems
        } else {
            sourceItems.filter {
                recordCategory(it) == selectedCategory
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Regresar"
                )
            }

            Column {
                Text(
                    text = "Explorador de registros",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Filtra registros locales, nube o ambos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            sourceOptions.forEachIndexed { index, source ->
                SegmentedButton(
                    selected = sourceFilter == source,
                    onClick = {
                        sourceFilter = source
                    },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = sourceOptions.size
                    ),
                    label = {
                        Text(source.label)
                    }
                )
            }
        }

        ScrollableTabRow(
            selectedTabIndex = categoryOptions.indexOf(selectedCategory),
            edgePadding = 0.dp
        ) {
            categoryOptions.forEach { category ->
                Tab(
                    selected = selectedCategory == category,
                    onClick = {
                        selectedCategory = category
                    },
                    text = {
                        Text(category.label)
                    }
                )
            }
        }

        Button(
            onClick = {
                try {
                    val file = exportHistoryToCsv(
                        fileStorage = fileStorage,
                        items = filteredItems
                    )

                    Toast.makeText(
                        context,
                        "CSV exportado: ${file.name}",
                        Toast.LENGTH_LONG
                    ).show()
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "Error al exportar CSV",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            enabled = filteredItems.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Exportar vista actual CSV")
        }

        if (filteredItems.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No hay registros para el filtro seleccionado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = filteredItems,
                    key = { it.key }
                ) { item ->
                    ActivityRow(
                        item = item,
                        onClick = {
                            detailItem = item
                        }
                    )
                }
            }
        }
    }

    if (detailItem != null) {
        ActivityDetailDialog(
            item = detailItem!!,
            onDismiss = {
                detailItem = null
            }
        )
    }
}

private fun recordCategory(item: ActivityItem): RecordCategory {
    return when (item) {
        is ActivityItem.GpsGoogle -> RecordCategory.GNSS
        is ActivityItem.GpsSensors -> RecordCategory.GNSS
        is ActivityItem.Media -> {
            if (item.data.type == MediaType.PHOTO.name) {
                RecordCategory.PHOTOS
            } else {
                RecordCategory.VIDEOS
            }
        }
        is ActivityItem.Audio -> RecordCategory.AUDIOS
        is ActivityItem.RemoteSample -> item.category
    }
}

@Composable
private fun ActivityRow(
    item: ActivityItem,
    onClick: () -> Unit
) {
    val dateFormat = remember {
        SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault())
    }

    val isNoSignal =
        item is ActivityItem.GpsSensors && item.data.latitude == null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = when {
                    isNoSignal -> MaterialTheme.colorScheme.error
                    item.isRemote -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                }
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isNoSignal) {
                            "${item.label} (Sin señal)"
                        } else {
                            item.label
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isNoSignal) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )

                    if (item.isRemote) {
                        Spacer(modifier = Modifier.width(8.dp))

                        SuggestionChip(
                            onClick = {},
                            label = {
                                Text(
                                    text = "Cloud",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.height(24.dp)
                        )
                    }
                }

                Text(
                    text = dateFormat.format(Date(item.timestamp)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = itemSubtitle(item),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null
            )
        }
    }
}

private fun itemSubtitle(item: ActivityItem): String {
    return when (item) {
        is ActivityItem.GpsGoogle -> {
            if (item.data.latitude != null && item.data.longitude != null) {
                "Lat: ${item.data.latitude} | Lon: ${item.data.longitude}"
            } else {
                "Coordenadas no disponibles"
            }
        }

        is ActivityItem.GpsSensors -> {
            if (item.data.latitude != null && item.data.longitude != null) {
                "Satélites: ${item.data.satellites ?: "N/D"} | Altitud: ${item.data.altitude ?: "N/D"} m"
            } else {
                "Sin fix satelital"
            }
        }

        is ActivityItem.Media -> {
            "${item.data.sizeBytes / 1024} KB" +
                    (item.data.durationMs?.let { " | ${it / 1000}s" } ?: "")
        }

        is ActivityItem.Audio -> {
            "${item.data.durationMs / 1000}s | ${item.data.sizeBytes / 1024} KB | ${item.data.format}"
        }

        is ActivityItem.RemoteSample -> item.detail
    }
}

private fun exportHistoryToCsv(
    fileStorage: FileStorageManager,
    items: List<ActivityItem>
): File {
    val csv = buildString {
        appendLine("timestamp,tipo,ruta")

        items.forEach { item ->
            appendLine(
                "${item.timestamp}," +
                        "${csvEscape(item.label)}," +
                        csvEscape(itemRoute(item))
            )
        }
    }

    val file = fileStorage.newExportFile()
    file.writeText(csv, Charsets.UTF_8)

    return file
}

private fun itemRoute(item: ActivityItem): String {
    return when (item) {
        is ActivityItem.Media -> item.data.filePath
        is ActivityItem.Audio -> item.data.filePath
        is ActivityItem.GpsGoogle -> ""
        is ActivityItem.GpsSensors -> ""
        is ActivityItem.RemoteSample -> "cloud:${item.key}"
    }
}

private fun csvEscape(value: String): String {
    val escaped = value.replace("\"", "\"\"")
    return "\"$escaped\""
}

@Composable
private fun ActivityDetailDialog(
    item: ActivityItem,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val mediaImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .build()
    }

    val dateFormat = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = item.label + if (item.isRemote) {
                    " (Nube)"
                } else {
                    " (Local)"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text("Fecha: ${dateFormat.format(Date(item.timestamp))}")

                Spacer(modifier = Modifier.height(8.dp))

                when (item) {
                    is ActivityItem.GpsGoogle -> {
                        Text("Latitud: ${item.data.latitude ?: "N/D"}")
                        Text("Longitud: ${item.data.longitude ?: "N/D"}")
                        Text("Precisión: ±${item.data.accuracy ?: "N/D"} m")
                        Text("Velocidad: ${item.data.speed ?: "N/D"} m/s")
                        Text("Bearing: ${item.data.bearing ?: "N/D"}")
                    }

                    is ActivityItem.GpsSensors -> {
                        if (item.data.latitude != null && item.data.longitude != null) {
                            Text("Latitud: ${item.data.latitude}")
                            Text("Longitud: ${item.data.longitude}")
                        } else {
                            Text(
                                text = "Estado: SIN SEÑAL",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text("Provider: ${item.data.provider}")
                        Text("Altitud: ${item.data.altitude ?: "N/D"} m")
                        Text("Satélites: ${item.data.satellites ?: "N/D"}")
                    }

                    is ActivityItem.Media -> {
                        Text("Tipo: ${item.data.type}")
                        Text("Tamaño: ${item.data.sizeBytes / 1024} KB")

                        item.data.durationMs?.let {
                            Text("Duración: ${it / 1000}s")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        AsyncImage(
                            model = File(item.data.filePath),
                            imageLoader = mediaImageLoader,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                openFile(
                                    context = context,
                                    path = item.data.filePath,
                                    mimeType = if (item.data.type == MediaType.PHOTO.name) {
                                        "image/*"
                                    } else {
                                        "video/*"
                                    }
                                )
                            }
                        ) {
                            Text(
                                text = if (item.data.type == MediaType.PHOTO.name) {
                                    "Ver foto"
                                } else {
                                    "Reproducir video"
                                }
                            )
                        }
                    }

                    is ActivityItem.Audio -> {
                        Text("Duración: ${item.data.durationMs / 1000}s")
                        Text("Tamaño: ${item.data.sizeBytes / 1024} KB")
                        Text("Formato: ${item.data.format}")

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                openFile(
                                    context = context,
                                    path = item.data.filePath,
                                    mimeType = "audio/*"
                                )
                            }
                        ) {
                            Text("Reproducir audio")
                        }
                    }
                    is ActivityItem.RemoteSample -> {
                        Text("Origen: Nube")
                        Text("Detalle: ${item.detail}")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Cerrar")
            }
        }
    )
}

private fun openFile(
    context: Context,
    path: String,
    mimeType: String
) {
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            File(path)
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

@Composable
private fun ProfileMetadataItem(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(4.dp))
    }
}