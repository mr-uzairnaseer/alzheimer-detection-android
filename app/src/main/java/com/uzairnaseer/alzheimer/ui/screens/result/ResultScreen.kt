package com.uzairnaseer.alzheimer.ui.screens.result

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.uzairnaseer.alzheimer.data.model.DoctorRecommendations
import com.uzairnaseer.alzheimer.domain.classifier.ClassScore
import com.uzairnaseer.alzheimer.domain.classifier.toClassScores
import com.uzairnaseer.alzheimer.ui.screens.home.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    predictionId: String,
    onNavigateBack: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val history by viewModel.history.collectAsState()
    val prediction = history.find { it.id.toString() == predictionId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Diagnosis Result") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (prediction == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Color(0xFFF5F5F5)),
                contentAlignment = Alignment.Center
            ) {
                Text("Result not found", color = Color.Gray)
            }
        } else {
            val isHealthy = prediction.predictedClass.contains("Non", ignoreCase = true)
            val classScores = prediction.classProbabilities.orEmpty().toClassScores()
            val recommendedDoctor = DoctorRecommendations.forStage(prediction.predictedClass)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Color(0xFFF5F5F5))
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                if (isHealthy) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(80.dp),
                                tint = if (isHealthy) Color(0xFF4CAF50) else Color(0xFFF44336)
                            )
                            
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            Text(
                                text = prediction.predictedClass,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isHealthy) Color(0xFF2E7D32) else Color(0xFFC62828)
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Text(
                                text = "Confidence Score",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                            
                            Text(
                                text = "${(prediction.confidence * 100).toInt()}%",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A237E)
                            )
                            
                            Spacer(modifier = Modifier.height(32.dp))
                            
                            LinearProgressIndicator(
                                progress = { prediction.confidence.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(CircleShape),
                                color = if (isHealthy) Color(0xFF4CAF50) else Color(0xFFF44336),
                                trackColor = Color(0xFFEEEEEE)
                            )
                        }
                    }

                    if (recommendedDoctor != null) {
                        Spacer(modifier = Modifier.height(24.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.LocalHospital,
                                        contentDescription = null,
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Recommended Doctor",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1B5E20)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = DoctorRecommendations.consultationMessage(prediction.predictedClass),
                                    fontSize = 13.sp,
                                    color = Color(0xFF33691E)
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = recommendedDoctor.name,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1B5E20)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = recommendedDoctor.specialty,
                                    fontSize = 14.sp,
                                    color = Color(0xFF388E3C)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = recommendedDoctor.hospital,
                                    fontSize = 14.sp,
                                    color = Color.DarkGray
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = recommendedDoctor.phone,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF1A237E)
                                )
                            }
                        }
                    }

                    if (classScores.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(24.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8EAF6))
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = "Model Debug — All Classes",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1A237E)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "If these scores stay identical across different MRI scans, the model input may still be wrong.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF5C6BC0)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                classScores.forEach { classScore ->
                                    ClassProbabilityRow(
                                        classScore = classScore,
                                        isTopResult = classScore.label == prediction.predictedClass
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Text(
                        "DISCLAIMER: This analysis is for educational purposes only and is not a substitute for professional medical advice, diagnosis, or treatment.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    Button(
                        onClick = onNavigateBack,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3F51B5))
                    ) {
                        Text("BACK TO DASHBOARD", fontWeight = FontWeight.Bold)
                    }
            }
        }
    }
}

@Composable
private fun ClassProbabilityRow(
    classScore: ClassScore,
    isTopResult: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = classScore.label,
                fontSize = 13.sp,
                fontWeight = if (isTopResult) FontWeight.Bold else FontWeight.Medium,
                color = if (isTopResult) Color(0xFF1A237E) else Color.DarkGray,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(classScore.probability * 100).toInt()}%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isTopResult) Color(0xFF1A237E) else Color.Gray
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { classScore.probability },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = if (isTopResult) Color(0xFF3F51B5) else Color(0xFF9FA8DA),
            trackColor = Color(0xFFEEEEEE)
        )
    }
}
