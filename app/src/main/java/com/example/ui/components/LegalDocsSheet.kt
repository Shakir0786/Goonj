package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GoonjTheme

enum class LegalDocType {
    PRIVACY_POLICY,
    TERMS_AND_CONDITIONS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocsSheet(
    docType: LegalDocType,
    onDismiss: () -> Unit,
) {
    val c = GoonjTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isPrivacy = docType == LegalDocType.PRIVACY_POLICY
    val accent = if (isPrivacy) c.teal else c.orange

    val sections = if (isPrivacy) {
        listOf(
            "1. केवल डिवाइस पर स्टोरेज (No Centralized Cloud Storage)" to
                "Goonj आपके ऑडियो नोट्स और रिप्लाई को किसी सेंट्रलाइज़्ड क्लाउड स्टोरेज सर्वर पर सेव नहीं करता। सभी रिकॉर्डिंग केवल आपके फोन के सुरक्षित लोकल स्टोरेज में रखी जाती हैं।",
            "2. P2P डायरेक्ट ट्रांसफर (Bluetooth / Wi-Fi Direct)" to
                "जब दो नज़दीकी डिवाइस संपर्क में आते हैं, तो नोट्स Bluetooth या Wi-Fi Direct के ज़रिए सीधे एक डिवाइस से दूसरे डिवाइस में ट्रांसफर होते हैं।",
            "3. लोकेशन परमिशन — केवल 5 km दायरा" to
                "लोकेशन परमिशन का इस्तेमाल केवल ऐप खोलने पर 5 किलोमीटर के दायरे में नज़दीकी नोट्स और डिवाइसेस खोजने के लिए किया जाता है। कोई बैकग्राउंड लोकेशन ट्रैकिंग नहीं की जाती।",
            "4. समय के साथ ऑटो-डिलीट" to
                "एक्सपायरी अवधि पूरी होने पर या 7 दिन से पुराने लोकल वॉयस नोट्स, रिप्लाई और ऑडियो फ़ाइलें समय-समय पर अपने आप डिलीट हो जाती हैं।",
            "5. माइक्रोफोन और AI सुरक्षा जांच" to
                "माइक्रोफोन का उपयोग केवल रिकॉर्डिंग बटन दबाने पर होता है। पोस्ट करने से पहले अभद्र भाषा व गाली-गलौज रोकने हेतु AI मॉडरेशन स्कैन किया जाता है।",
            "6. Google साइन-इन और प्रोफ़ाइल" to
                "पोस्टिंग और रिप्लाई के लिए Google साइन-इन का उपयोग आपकी पहचान सत्यापित करने और सुरक्षित कम्युनिटी बनाए रखने के लिए किया जाता है।",
        )
    } else {
        listOf(
            "1. कम्युनिटी सुरक्षा और आचरण" to
                "यूज़र्स को गाली-गलौज, अभद्र भाषा, घृणास्पद कंटेंट, धमकी, स्पैम या किसी की निजता भंग करने वाली ऑडियो रिकॉर्डिंग पोस्ट करने की अनुमति नहीं है।",
            "2. ऑटोमेटेड AI मॉडरेशन" to
                "पोस्ट करने से पहले ऐप AI-आधारित मॉडरेशन से ऑडियो और टेक्स्ट की जांच करता है। उल्लंघन पाए जाने पर कंटेंट को तुरंत ब्लॉक और डिवाइस से डिलीट किया जा सकता है।",
            "3. P2P शेयरिंग की ज़िम्मेदारी" to
                "Bluetooth या Wi-Fi Direct के ज़रिए भेजे और प्राप्त किए जाने वाले वॉयस नोट्स की ज़िम्मेदारी संबंधित यूज़र्स की होगी।",
            "4. अस्थायी डेटा और ऑटो-डिलीट" to
                "यह ऐप लोकल और अस्थायी ऑडियो नोट्स के लिए बना है; पुराने या एक्सपायर्ड नोट्स स्वतः हट जाएंगे और उनका सेंट्रल बैकअप उपलब्ध नहीं होगा।",
            "5. 5 km खोज सीमा" to
                "नज़दीकी डिस्कवरी केवल 5 किलोमीटर के स्थानीय दायरे तक सीमित है। ऐप का उपयोग केवल कानून-सम्मत स्थानीय संवाद और मनोरंजन के लिए करें।",
            "6. शर्तों में बदलाव" to
                "सुरक्षा और बेहतर अनुभव के लिए समय-समय पर Privacy Policy व Terms में अपडेट किए जा सकते हैं। ऐप का लगातार उपयोग इन शर्तों की स्वीकृति माना जाएगा।",
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        contentColor = c.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isPrivacy) Icons.Rounded.PrivacyTip else Icons.Rounded.Description,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isPrivacy) {
                            stringResource(R.string.privacy_policy_title)
                        } else {
                            stringResource(R.string.terms_title)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary,
                    )
                    Text(
                        text = "Goonj Local Audio · अंतिम अपडेट: दिसंबर 2026",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
            }

            sections.forEach { (heading, body) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surfaceElevated)
                        .border(1.dp, c.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("legal_sheet_close_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = c.onAccent,
                ),
            ) {
                Text(
                    text = "समझ गया",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
