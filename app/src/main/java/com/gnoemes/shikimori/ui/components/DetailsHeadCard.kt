package com.gnoemes.shikimori.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DetailsHeadCard(
        image: String?,
        contentDescription: String?,
        pairs: List<Pair<String, String?>>,
        job: String?,
        modifier: Modifier = Modifier
) {
    Row(
            modifier = modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ShikimoriImage(
                    url = image,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(width = 140.dp, height = 160.dp)
            )
            if (!job.isNullOrBlank()) {
                Text(
                        text = job,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
        Column(modifier = Modifier.padding(start = 8.dp)) {
            pairs.filter { !it.second.isNullOrBlank() }.forEachIndexed { index, (label, value) ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                        text = value.orEmpty(),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}