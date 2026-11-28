package com.mycomicstory.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ComicHomeScreen()
                }
            }
        }
    }
}

@Composable
private fun ComicHomeScreen() {
    var arabic by remember { mutableStateOf(true) }
    var idea by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }

    val title = if (arabic) "قصتي المصوّرة" else "My Comic Story"
    val subtitle = if (arabic) "حوّل فكرتك إلى قصة مصوّرة"
        else "Turn your idea into an illustrated comic"

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { arabic = !arabic }) {
                Text(if (arabic) "English" else "العربية")
            }
        }
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyLarge)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    if (arabic) "ابدأ بفكرتك" else "Start with your idea",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = idea,
                    onValueChange = { idea = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    label = { Text(if (arabic) "فكرة القصة" else "Story idea") }
                )
            }
        }

        OutlinedTextField(
            value = author,
            onValueChange = { author = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(if (arabic) "اسم المؤلف الافتراضي" else "Default author name") },
            supportingText = {
                Text(if (arabic) "سيظهر الاسم على الغلاف وكعلامة مائية على الصفحات"
                    else "Used on the cover and as a page watermark")
            }
        )

        Text(if (arabic) "الخطوات القادمة" else "Coming next",
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        listOf(
            if (arabic) "اختيار نوع القصة وطولها" else "Choose genre and story length",
            if (arabic) "تقسيم القصة إلى مشاهد وصفحات" else "Organize chapters, scenes, and pages",
            if (arabic) "تصميم الغلاف والعلامة المائية" else "Design the cover and author watermark",
            if (arabic) "تصدير القصة إلى PDF" else "Export the story to PDF"
        ).forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }

        Button(
            onClick = { /* Story setup flow is the next milestone. */ },
            modifier = Modifier.fillMaxWidth(),
            enabled = idea.isNotBlank()
        ) {
            Text(if (arabic) "إنشاء قصة — قريبًا" else "Create story — coming soon")
        }
        Text(
            if (arabic) "التطبيق قيد التطوير — لن نضيف خدمات مدفوعة."
            else "In development — paid services will not be required.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
