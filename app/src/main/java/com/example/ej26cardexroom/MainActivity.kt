package com.example.ej26cardexroom

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ej26cardexroom.data.local.AppDatabase
import com.example.ej26cardexroom.data.local.CardexDetalle
import com.example.ej26cardexroom.data.local.CardexRepository
import com.example.ej26cardexroom.data.local.MateriaEntity
import com.example.ej26cardexroom.viewmodel.CardexViewModel
import com.example.ej26cardexroom.viewmodel.ModoFiltro
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: CardexViewModel by viewModels {
        val db = AppDatabase.getDatabase(this)
        val repository = CardexRepository(
            materiaDao = db.materiaDao(),
            cardexDao = db.cardexDao()
        )
        CardexViewModel.Factory(repository)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CardexScreen(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CardexScreen(
    viewModel: CardexViewModel = viewModel()
) {
    val materias by viewModel.materias.collectAsStateWithLifecycle()
    val registros by viewModel.registros.collectAsStateWithLifecycle()
    val faltantes by viewModel.materiasFaltantes.collectAsStateWithLifecycle()
    val semestresConRegistros by viewModel.semestresConRegistros.collectAsStateWithLifecycle()
    val semestresConFaltantes by viewModel.semestresConFaltantes.collectAsStateWithLifecycle()
    val creditos by viewModel.creditosFiltrados.collectAsStateWithLifecycle()
    val promedio by viewModel.promedioFiltrado.collectAsStateWithLifecycle()

    val modoFiltro by viewModel.modoFiltro.collectAsStateWithLifecycle()
    val semestreFiltro by viewModel.semestreFiltro.collectAsStateWithLifecycle()
    val semestreFaltantesFiltro by viewModel.semestreFaltantesFiltro.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cárdex con Room") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            FormularioCardex(
                materias = materias,
                materiaSeleccionada = viewModel.materiaSeleccionada,
                semestreCursado = viewModel.semestreCursado,
                anio = viewModel.anio,
                periodo = viewModel.periodo,
                calificacion = viewModel.calificacion,
                editando = viewModel.editandoId != null,
                onMateriaSeleccionada = { viewModel.seleccionarMateria(it) },
                onSemestreChange = { viewModel.semestreCursado = it },
                onAnioChange = { viewModel.anio = it },
                onPeriodoChange = { viewModel.periodo = it },
                onCalificacionChange = { viewModel.calificacion = it },
                onGuardar = {
                    scope.launch {
                        val mensaje = viewModel.guardar()
                        Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                    }
                },
                onLimpiar = { viewModel.limpiarFormulario() }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ResumenCard(
                creditos = creditos,
                promedio = promedio
            )

            Spacer(modifier = Modifier.height(12.dp))

            FiltrosCard(
                modoFiltro = modoFiltro,
                semestresRegistros = semestresConRegistros,
                semestreRegistroSeleccionado = semestreFiltro,
                semestresFaltantes = semestresConFaltantes,
                semestreFaltanteSeleccionado = semestreFaltantesFiltro,
                onModoSeleccionado = { viewModel.setModoFiltro(it) },
                onSemestreRegistroSeleccionado = { viewModel.setSemestreFiltro(it) },
                onSemestreFaltanteSeleccionado = { viewModel.setSemestreFaltantesFiltro(it) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (modoFiltro) {
                ModoFiltro.TODOS, ModoFiltro.POR_SEMESTRE -> {
                    Text(
                        text = if (modoFiltro == ModoFiltro.TODOS) "Registros del cárdex" else "Registros por semestre",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ListaRegistros(
                        registros = registros,
                        onEditar = { viewModel.cargarParaEditar(it) },
                        onEliminar = { viewModel.eliminar(it) }
                    )
                }

                ModoFiltro.FALTANTES -> {
                    Text(
                        text = "Materias faltantes",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ListaFaltantes(faltantes)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FormularioCardex(
    materias: List<MateriaEntity>,
    materiaSeleccionada: MateriaEntity?,
    semestreCursado: String,
    anio: String,
    periodo: String,
    calificacion: String,
    editando: Boolean,
    onMateriaSeleccionada: (MateriaEntity) -> Unit,
    onSemestreChange: (String) -> Unit,
    onAnioChange: (String) -> Unit,
    onPeriodoChange: (String) -> Unit,
    onCalificacionChange: (String) -> Unit,
    onGuardar: () -> Unit,
    onLimpiar: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = if (editando) "Editar registro" else "Nuevo registro",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = materiaSeleccionada?.let { "${it.clave} - ${it.nombre}" } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Materia") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    if (materias.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No hay materias cargadas") },
                            enabled = false,
                            onClick = {}
                        )
                    } else {
                        materias.forEach { materia ->
                            DropdownMenuItem(
                                text = { Text("${materia.clave} - ${materia.nombre}") },
                                onClick = {
                                    onMateriaSeleccionada(materia)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = semestreCursado,
                onValueChange = onSemestreChange,
                label = { Text("Semestre en que se cursó") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = anio,
                onValueChange = onAnioChange,
                label = { Text("Año en que se cursó") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text("Período")
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = periodo == "Enero-Junio",
                    onClick = { onPeriodoChange("Enero-Junio") },
                    label = { Text("Enero-Junio") }
                )

                FilterChip(
                    selected = periodo == "Agosto-Diciembre",
                    onClick = { onPeriodoChange("Agosto-Diciembre") },
                    label = { Text("Agosto-Diciembre") }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = calificacion,
                onValueChange = onCalificacionChange,
                label = { Text("Calificación") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onGuardar) {
                    Text(if (editando) "Actualizar" else "Guardar")
                }

                TextButton(onClick = onLimpiar) {
                    Text("Limpiar")
                }
            }
        }
    }
}

@Composable
fun ResumenCard(
    creditos: Int,
    promedio: Double
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Resumen académico",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("Créditos aprobados: $creditos")
            Text("Promedio: ${"%.2f".format(promedio)}")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FiltrosCard(
    modoFiltro: ModoFiltro,
    semestresRegistros: List<Int>,
    semestreRegistroSeleccionado: Int?,
    semestresFaltantes: List<Int>,
    semestreFaltanteSeleccionado: Int?,
    onModoSeleccionado: (ModoFiltro) -> Unit,
    onSemestreRegistroSeleccionado: (Int?) -> Unit,
    onSemestreFaltanteSeleccionado: (Int?) -> Unit
) {
    var expandedSemestresRegistros by remember { mutableStateOf(false) }
    var expandedSemestresFaltantes by remember { mutableStateOf(false) }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Filtros",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = modoFiltro == ModoFiltro.TODOS,
                    onClick = { onModoSeleccionado(ModoFiltro.TODOS) },
                    label = { Text("Todos") }
                )

                FilterChip(
                    selected = modoFiltro == ModoFiltro.POR_SEMESTRE,
                    onClick = { onModoSeleccionado(ModoFiltro.POR_SEMESTRE) },
                    label = { Text("Por semestre") }
                )

                FilterChip(
                    selected = modoFiltro == ModoFiltro.FALTANTES,
                    onClick = { onModoSeleccionado(ModoFiltro.FALTANTES) },
                    label = { Text("Faltantes") }
                )
            }

            if (modoFiltro == ModoFiltro.POR_SEMESTRE) {
                Spacer(modifier = Modifier.height(12.dp))

                ExposedDropdownMenuBox(
                    expanded = expandedSemestresRegistros,
                    onExpandedChange = { expandedSemestresRegistros = !expandedSemestresRegistros }
                ) {
                    OutlinedTextField(
                        value = semestreRegistroSeleccionado?.let { "Semestre $it" } ?: "Selecciona semestre",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Filtrar por semestre") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSemestresRegistros)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = expandedSemestresRegistros,
                        onDismissRequest = { expandedSemestresRegistros = false }
                    ) {
                        if (semestresRegistros.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No hay registros") },
                                enabled = false,
                                onClick = {}
                            )
                        } else {
                            semestresRegistros.forEach { semestre ->
                                DropdownMenuItem(
                                    text = { Text("Semestre $semestre") },
                                    onClick = {
                                        onSemestreRegistroSeleccionado(semestre)
                                        expandedSemestresRegistros = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (modoFiltro == ModoFiltro.FALTANTES) {
                Spacer(modifier = Modifier.height(12.dp))

                ExposedDropdownMenuBox(
                    expanded = expandedSemestresFaltantes,
                    onExpandedChange = { expandedSemestresFaltantes = !expandedSemestresFaltantes }
                ) {
                    OutlinedTextField(
                        value = semestreFaltanteSeleccionado?.let { "Semestre $it" } ?: "Todos",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Semestre de faltantes") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSemestresFaltantes)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = expandedSemestresFaltantes,
                        onDismissRequest = { expandedSemestresFaltantes = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Todos") },
                            onClick = {
                                onSemestreFaltanteSeleccionado(null)
                                expandedSemestresFaltantes = false
                            }
                        )

                        if (semestresFaltantes.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No hay materias") },
                                enabled = false,
                                onClick = {}
                            )
                        } else {
                            semestresFaltantes.forEach { semestre ->
                                DropdownMenuItem(
                                    text = { Text("Semestre $semestre") },
                                    onClick = {
                                        onSemestreFaltanteSeleccionado(semestre)
                                        expandedSemestresFaltantes = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ListaRegistros(
    registros: List<CardexDetalle>,
    onEditar: (CardexDetalle) -> Unit,
    onEliminar: (CardexDetalle) -> Unit
) {
    if (registros.isEmpty()) {
        Text("No hay registros.")
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        registros.forEach { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "${item.materiaClave} - ${item.nombre}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text("Créditos: ${item.creditos}")
                    Text("Semestre: ${item.semestreCursado} | Año: ${item.anio}")
                    Text("Período: ${item.periodo}")
                    Text("Calificación: ${item.calificacion}")

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onEditar(item) }) {
                            Text("Editar")
                        }
                        TextButton(onClick = { onEliminar(item) }) {
                            Text("Eliminar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ListaFaltantes(faltantes: List<MateriaEntity>) {
    if (faltantes.isEmpty()) {
        Text("No hay materias faltantes.")
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        faltantes.forEach { materia ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "${materia.clave} - ${materia.nombre}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text("Créditos: ${materia.creditos}")
                    Text("Semestre del plan: ${materia.semestrePlan}")
                }
            }
        }
    }
}
