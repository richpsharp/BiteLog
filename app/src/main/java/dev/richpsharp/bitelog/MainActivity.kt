package dev.richpsharp.bitelog

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.richpsharp.bitelog.ui.theme.BiteLogTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BiteLogTheme {
                BiteLogApp()
            }
        }
    }
}

private enum class BiteLogScreen(val title: String) {
    Home("Log"),
    Review("Review"),
    Settings("Settings"),
}

private data class FoodLogEntry(
    val mealName: String,
    val timeLabel: String,
    val itemSummary: String,
)

private data class ReviewFoodItem(
    val id: Int,
    val name: String,
    val confidence: String,
    val checked: Boolean,
)

private val sampleLogEntries = listOf(
    FoodLogEntry(
        mealName = "Lunch",
        timeLabel = "Today, 12:42 PM",
        itemSummary = "Grilled chicken, rice, avocado, mixed greens",
    ),
    FoodLogEntry(
        mealName = "Breakfast",
        timeLabel = "Today, 8:10 AM",
        itemSummary = "Greek yogurt, blueberries, granola",
    ),
    FoodLogEntry(
        mealName = "Dinner",
        timeLabel = "Yesterday, 7:18 PM",
        itemSummary = "Salmon, roasted potatoes, asparagus",
    ),
)

private val sampleReviewItems = listOf(
    ReviewFoodItem(1, "Scrambled eggs", "High confidence", true),
    ReviewFoodItem(2, "Sourdough toast", "Medium confidence", true),
    ReviewFoodItem(3, "Orange slices", "Medium confidence", false),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BiteLogApp(modifier: Modifier = Modifier) {
    var selectedScreen by remember { mutableStateOf(BiteLogScreen.Home) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "BiteLog",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Photo first. You approve the log.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PrimaryTabRow(selectedTabIndex = selectedScreen.ordinal) {
                BiteLogScreen.entries.forEach { screen ->
                    Tab(
                        selected = selectedScreen == screen,
                        onClick = { selectedScreen = screen },
                        text = { Text(screen.title) },
                    )
                }
            }

            when (selectedScreen) {
                BiteLogScreen.Home -> HomeScreen(
                    entries = sampleLogEntries,
                    onAddFood = { selectedScreen = BiteLogScreen.Review },
                )
                BiteLogScreen.Review -> ReviewScreen()
                BiteLogScreen.Settings -> SettingsScreen()
            }
        }
    }
}

@Composable
private fun HomeScreen(
    entries: List<FoodLogEntry>,
    onAddFood: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Running food log",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Newest meals appear first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(onClick = onAddFood) {
                    Text("Add")
                }
            }
        }

        items(entries) { entry ->
            FoodEntryCard(entry = entry)
        }
    }
}

@Composable
private fun FoodEntryCard(entry: FoodLogEntry, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PhotoThumbnail()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = entry.mealName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = entry.timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = entry.itemSummary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun ReviewScreen(modifier: Modifier = Modifier) {
    val reviewItems = remember {
        mutableStateListOf<ReviewFoodItem>().apply {
            addAll(sampleReviewItems)
        }
    }
    var manualItem by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Review detected foods",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Confirm what belongs in the log before saving.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            PhotoAnalysisPrototype()
        }

        item {
            FakeFoodPhoto()
        }

        items(
            items = reviewItems,
            key = { it.id },
        ) { item ->
            ReviewItemRow(
                item = item,
                onCheckedChange = { checked ->
                    val index = reviewItems.indexOf(item)
                    if (index >= 0) {
                        reviewItems[index] = item.copy(checked = checked)
                    }
                },
                onNameChange = { name ->
                    val index = reviewItems.indexOf(item)
                    if (index >= 0) {
                        reviewItems[index] = item.copy(name = name)
                    }
                },
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = manualItem,
                    onValueChange = { manualItem = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Add missing item") },
                    singleLine = true,
                )
                Button(
                    onClick = {
                        if (manualItem.isNotBlank()) {
                            reviewItems.add(
                                ReviewFoodItem(
                                    id = (reviewItems.maxOfOrNull { it.id } ?: 0) + 1,
                                    name = manualItem.trim(),
                                    confidence = "Added manually",
                                    checked = true,
                                ),
                            )
                            manualItem = ""
                        }
                    },
                ) {
                    Text("Add")
                }
            }
        }

        item {
            Button(
                onClick = { },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save confirmed items")
            }
        }
    }
}

@Composable
private fun PhotoAnalysisPrototype(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var apiKey by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var analysisResult by remember { mutableStateOf<String?>(null) }
    var analysisError by remember { mutableStateOf<String?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        selectedImageUri = uri
        analysisResult = null
        analysisError = null
        selectedImage = uri?.let {
            try {
                loadImageBitmap(context = context, imageUri = it)
            } catch (exception: Exception) {
                analysisError = "Could not preview selected image: ${exception.message}"
                null
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "OpenAI photo analysis prototype",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Pick a food photo, send it to vision, and inspect the JSON result.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("OpenAI API key") },
                placeholder = { Text("sk-...") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
            )

            selectedImage?.let { imageBitmap ->
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Selected food photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Pick photo")
                }

                Button(
                    onClick = {
                        val imageUri = selectedImageUri
                        if (imageUri == null) {
                            analysisError = "Pick a food photo first."
                            return@Button
                        }
                        if (apiKey.isBlank()) {
                            analysisError = "Enter an OpenAI API key first."
                            return@Button
                        }

                        isAnalyzing = true
                        analysisResult = null
                        analysisError = null
                        coroutineScope.launch {
                            try {
                                analysisResult = OpenAiFoodAnalyzer.analyzeFoodPhoto(
                                    contentResolver = context.contentResolver,
                                    imageUri = imageUri,
                                    apiKey = apiKey.trim(),
                                )
                            } catch (exception: Exception) {
                                analysisError = exception.message ?: "Food photo analysis failed."
                            } finally {
                                isAnalyzing = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !isAnalyzing,
                ) {
                    Text(if (isAnalyzing) "Analyzing" else "Analyze")
                }
            }

            analysisError?.let { errorText ->
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            analysisResult?.let { resultText ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Text(
                        text = resultText,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewItemRow(
    item: ReviewFoodItem,
    onCheckedChange: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = item.checked,
                onCheckedChange = onCheckedChange,
            )
            Column(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = item.name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Food item") },
                )
                Text(
                    text = item.confidence,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen(modifier: Modifier = Modifier) {
    var apiKey by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "The key is only held in this prototype screen for now.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("OpenAI API key") },
            placeholder = { Text("sk-...") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )

        Button(
            onClick = { },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Save key")
        }
    }
}

@Composable
private fun PhotoThumbnail(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Meal",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun FakeFoodPhoto(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(alpha = 0.72f),
            ) {
                Text(
                    text = "Photo preview placeholder",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Sample breakfast plate",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

private fun loadImageBitmap(context: Context, imageUri: Uri): ImageBitmap {
    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, imageUri)
        ImageDecoder.decodeBitmap(source)
    } else {
        context.contentResolver.openInputStream(imageUri)?.use { inputStream ->
            BitmapFactory.decodeStream(inputStream)
        } ?: error("Could not decode selected image.")
    }

    return bitmap.asImageBitmap()
}

@Preview(showBackground = true)
@Composable
fun BiteLogAppPreview() {
    BiteLogTheme {
        BiteLogApp()
    }
}
