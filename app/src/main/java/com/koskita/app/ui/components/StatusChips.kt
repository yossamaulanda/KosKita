package com.koskita.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.koskita.app.data.model.ReportStatus
import com.koskita.app.data.model.SurveyStatus
import com.koskita.app.data.model.VerificationStatus
import com.koskita.app.ui.theme.KosBlue
import com.koskita.app.ui.theme.KosBlueLight
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosGreenLight
import com.koskita.app.ui.theme.KosOrangeLight
import com.koskita.app.ui.theme.KosRed
import com.koskita.app.ui.theme.KosRedLight
import com.koskita.app.ui.theme.KosSurface
import com.koskita.app.ui.theme.KosText
import com.koskita.app.ui.theme.KosTextSecondary

private val PendingText = Color(0xFF8A5A00)

/**
 * Lencana Terverifikasi. Pemanggil WAJIB hanya menampilkannya bila
 * [com.koskita.app.data.model.Kos.showVerifiedBadge] bernilai true.
 */
@Composable
fun VerifiedBadge(modifier: Modifier = Modifier, label: String = "Terverifikasi") {
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = KosGreenLight) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Filled.Verified, contentDescription = null, tint = KosGreen, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = KosGreen)
        }
    }
}

@Composable
fun StatusChip(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = container) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = content
        )
    }
}

@Composable
fun NeutralChip(text: String, modifier: Modifier = Modifier) =
    StatusChip(text, KosSurface, KosText, modifier)

@Composable
fun SurveyStatusChip(status: SurveyStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        SurveyStatus.PENDING -> KosOrangeLight to PendingText
        SurveyStatus.ACCEPTED -> KosGreenLight to KosGreen
        SurveyStatus.REJECTED -> KosRedLight to KosRed
        SurveyStatus.COMPLETED -> KosBlueLight to KosBlue
    }
    StatusChip(status.label, bg, fg, modifier)
}

@Composable
fun ReportStatusChip(status: ReportStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        ReportStatus.PENDING -> KosOrangeLight to PendingText
        ReportStatus.REVIEWED -> KosBlueLight to KosBlue
        ReportStatus.RESOLVED -> KosGreenLight to KosGreen
        ReportStatus.REJECTED -> KosSurface to KosTextSecondary
    }
    StatusChip(status.label, bg, fg, modifier)
}

@Composable
fun VerificationStatusChip(status: VerificationStatus, modifier: Modifier = Modifier) {
    when (status) {
        VerificationStatus.VERIFIED -> VerifiedBadge(modifier)
        VerificationStatus.PENDING -> StatusChip(status.label, KosOrangeLight, PendingText, modifier)
        VerificationStatus.REJECTED -> StatusChip(status.label, KosRedLight, KosRed, modifier)
    }
}
