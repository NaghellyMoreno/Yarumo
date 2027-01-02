package com.naghellymoreno.yarumo.feature.archivos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.feature.documentos.DocumentosViewModel
import com.naghellymoreno.yarumo.feature.documentos.ListaDocumentos

@Composable
fun ArchivosScreen(onDocumento: (DocumentoId) -> Unit, viewModel: DocumentosViewModel = hiltViewModel()) {
    val documentos by viewModel.documentos.collectAsStateWithLifecycle()
    documentos?.let { ListaDocumentos(it, viewModel::miniatura, onDocumento) }
}
