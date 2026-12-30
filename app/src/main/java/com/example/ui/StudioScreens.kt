package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ImageAspectOption
import com.example.ui.components.CosmicGlassCard
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.CosmicOrb
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.rememberTtsSpeaker
import com.example.ui.components.saveBitmapToGallery
import com.example.ui.components.shareBitmap
import com.example.ui.components.sharePlainText
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicError
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SpaceGlassBorder
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.StarMist
import com.example.ui.theme.StarMuted
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StarlightGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageStudioScreen(
    state: ImageGenState,
    onGenerate: (String, ImageAspectOption, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var prompt by remember { mutableStateOf("") }
    var selectedAspect by remember { mutableStateOf(ImageAspectOption.SQUARE) }
    var selectedStyle by remember { mutableStateOf("سینمایی فضایی") }

    val styles = listOf(
        "سینمایی فضایی",
        "واقع‌گرایانه",
        "نقاشی دیجیتال",
        "انیمه",
        "سه‌بعدی",
        "مینیمال"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "استودیوی ساخت تصویر فضایی",
                    style = MaterialTheme.typography.titleLarge,
                    color = StarWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "تصویر دلخواهت را توصیف کن تا هوش مصنوعی آرشام (Nano Banana 2.1) آن را خلق کند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StarMist
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("توضیح تصویر (فارسی یا انگلیسی)") },
                    placeholder = { Text("مثلاً: فضانورد ایرانی در میان کهکشان بنفش با نورهای نئونی") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CosmicCyan,
                        unfocusedBorderColor = SpaceGlassBorder,
                        focusedTextColor = StarWhite,
                        unfocusedTextColor = StarWhite,
                        focusedLabelColor = CosmicCyan,
                        unfocusedLabelColor = StarMist,
                        focusedContainerColor = SpaceSurface.copy(alpha = 0.6f),
                        unfocusedContainerColor = SpaceSurface.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("image_prompt_input")
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("نسبت تصویر", style = MaterialTheme.typography.labelMedium, color = StarMist)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ImageAspectOption.entries.forEach { option ->
                        FilterChip(
                            selected = selectedAspect == option,
                            onClick = { selectedAspect = option },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CosmicCyan.copy(alpha = 0.22f),
                                selectedLabelColor = CosmicCyan,
                                labelColor = StarMist
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("سبک هنری", style = MaterialTheme.typography.labelMedium, color = StarMist)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    styles.forEach { style ->
                        FilterChip(
                            selected = selectedStyle == style,
                            onClick = { selectedStyle = style },
                            label = { Text(style) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NebulaViolet.copy(alpha = 0.28f),
                                selectedLabelColor = StarWhite,
                                labelColor = StarMist
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                CosmicGradientButton(
                    onClick = { onGenerate(prompt, selectedAspect, selectedStyle) },
                    enabled = prompt.isNotBlank() && state !is ImageGenState.Loading,
                    modifier = Modifier.fillMaxWidth().testTag("generate_image_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state is ImageGenState.Loading) "در حال خلق تصویر..." else "ساخت تصویر با هوش مصنوعی",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        when (state) {
            is ImageGenState.Idle -> {
                CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CosmicOrb(size = 86.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "اثر هنری بعدی تو اینجا نمایش داده می‌شود",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StarMist,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            is ImageGenState.Loading -> {
                CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = CosmicCyan, strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            "در حال پردازش و خلق تصویر (ممکن است ۳۰ تا ۶۰ ثانیه طول بکشد)...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StarWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            is ImageGenState.Success -> {
                CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Image(
                            bitmap = state.bitmap.asImageBitmap(),
                            contentDescription = "تصویر ساخته‌شده توسط Arsham AI",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = state.prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = StarMist
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { saveBitmapToGallery(context, state.bitmap) },
                                border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).testTag("save_image_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = CosmicCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ذخیره", color = CosmicCyan)
                            }
                            OutlinedButton(
                                onClick = { shareBitmap(context, state.bitmap) },
                                border = BorderStroke(1.dp, NebulaViolet.copy(alpha = 0.7f)),
                                modifier = Modifier.weight(1f).testTag("share_image_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = StarWhite, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("اشتراک", color = StarWhite)
                            }
                        }
                    }
                }
            }

            is ImageGenState.Error -> {
                CosmicGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = CosmicError.copy(alpha = 0.14f),
                    borderColor = CosmicError.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "خطا در ساخت تصویر",
                            style = MaterialTheme.typography.titleSmall,
                            color = CosmicError
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = StarWhite
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreativeStudioScreen(
    videoState: TextGenState,
    musicState: TextGenState,
    onGenerateVideoScript: (String, String) -> Unit,
    onGenerateMusicLyrics: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val speakText = rememberTtsSpeaker()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Video, 1 = Music

    var videoPrompt by remember { mutableStateOf("") }
    var videoFormat by remember { mutableStateOf("ریلز / کوتاه") }
    val videoFormats = listOf("ریلز / کوتاه", "سینمایی علمی‌تخیلی", "تبلیغاتی", "مستند فضایی")

    var musicPrompt by remember { mutableStateOf("") }
    var musicGenre by remember { mutableStateOf("پاپ فضایی") }
    val musicGenres = listOf("پاپ فضایی", "رپ / هیپ‌هاپ", "الکترونیک", "سنتی تلفیقی", "لالایی")

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = CosmicCyan.copy(alpha = 0.22f),
                    activeContentColor = CosmicCyan,
                    inactiveContainerColor = SpaceSurface.copy(alpha = 0.6f),
                    inactiveContentColor = StarMist
                ),
                modifier = Modifier.testTag("studio_video_tab")
            ) {
                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("سناریوی ویدیو")
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = NebulaViolet.copy(alpha = 0.30f),
                    activeContentColor = StarWhite,
                    inactiveContainerColor = SpaceSurface.copy(alpha = 0.6f),
                    inactiveContentColor = StarMist
                ),
                modifier = Modifier.testTag("studio_music_tab")
            ) {
                Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("آهنگ و ترانه")
            }
        }

        // Honest platform capability note
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = StarlightGold.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, StarlightGold.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = StarlightGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedTab == 0) {
                        "تولید مستقیم فایل ویدیویی MP4 در این نسخه ابری پشتیبانی نمی‌شود؛ این استودیو سناریوی کامل، استوری‌بورد و پرامپت انگلیسی سکانس‌ها را با هوش مصنوعی می‌سازد."
                    } else {
                        "تولید مستقیم فایل صوتی MP3 در این نسخه ابری پشتیبانی نمی‌شود؛ این استودیو ترانه کامل، گام، تمپو، آکورد و تنظیم قطعه را می‌سازد و امکان پخش صوتی متن دارد."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = StarlightGold
                )
            }
        }

        val activeState = if (selectedTab == 0) videoState else musicState
        val isBusy = activeState is TextGenState.Loading || activeState is TextGenState.Streaming

        CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (selectedTab == 0) "طراحی ویدیو و استوری‌بورد" else "ترانه‌سرایی و آهنگسازی",
                    style = MaterialTheme.typography.titleLarge,
                    color = StarWhite
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = if (selectedTab == 0) videoPrompt else musicPrompt,
                    onValueChange = { if (selectedTab == 0) videoPrompt = it else musicPrompt = it },
                    label = {
                        Text(if (selectedTab == 0) "موضوع و داستان ویدیو" else "حال‌وهوا و موضوع آهنگ")
                    },
                    placeholder = {
                        Text(
                            if (selectedTab == 0) "مثلاً: یک کلیپ انگیزشی درباره کشف سیاره جدید"
                            else "مثلاً: یک ترانه احساسی درباره دلتنگی زیر آسمان پرستاره"
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CosmicCyan,
                        unfocusedBorderColor = SpaceGlassBorder,
                        focusedTextColor = StarWhite,
                        unfocusedTextColor = StarWhite,
                        focusedLabelColor = CosmicCyan,
                        unfocusedLabelColor = StarMist,
                        focusedContainerColor = SpaceSurface.copy(alpha = 0.6f),
                        unfocusedContainerColor = SpaceSurface.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("studio_prompt_input")
                )

                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val chips = if (selectedTab == 0) videoFormats else musicGenres
                    chips.forEach { chip ->
                        val isSelected = if (selectedTab == 0) videoFormat == chip else musicGenre == chip
                        FilterChip(
                            selected = isSelected,
                            onClick = { if (selectedTab == 0) videoFormat = chip else musicGenre = chip },
                            label = { Text(chip) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CosmicCyan.copy(alpha = 0.22f),
                                selectedLabelColor = CosmicCyan,
                                labelColor = StarMist
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                CosmicGradientButton(
                    onClick = {
                        if (selectedTab == 0) onGenerateVideoScript(videoPrompt, videoFormat)
                        else onGenerateMusicLyrics(musicPrompt, musicGenre)
                    },
                    enabled = (if (selectedTab == 0) videoPrompt else musicPrompt).isNotBlank() && !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("studio_generate_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBusy) "در حال خلق اثر..." else if (selectedTab == 0) "ساخت سناریوی ویدیو" else "ساخت آهنگ و ترانه",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        when (activeState) {
            is TextGenState.Idle -> {
                Text(
                    "پاسخ هوش مصنوعی پس از فشردن دکمه ساخت در اینجا نمایش داده می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StarMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            }
            is TextGenState.Loading -> {
                CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = CosmicCyan, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("در حال نگارش خلاقانه...", color = StarWhite)
                    }
                }
            }
            is TextGenState.Streaming -> {
                CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = activeState.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = StarWhite,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            is TextGenState.Success -> {
                CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = activeState.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = StarWhite
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { speakText(activeState.text) },
                                border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = CosmicCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("شنیدن", color = CosmicCyan)
                            }
                            OutlinedButton(
                                onClick = { copyTextToClipboard(context, activeState.text) },
                                border = BorderStroke(1.dp, SpaceGlassBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = StarWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("کپی", color = StarWhite)
                            }
                            OutlinedButton(
                                onClick = { sharePlainText(context, activeState.text) },
                                border = BorderStroke(1.dp, NebulaViolet.copy(alpha = 0.7f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = StarWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ارسال", color = StarWhite)
                            }
                        }
                    }
                }
            }
            is TextGenState.Error -> {
                CosmicGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = CosmicError.copy(alpha = 0.14f),
                    borderColor = CosmicError.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = activeState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CosmicError,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
