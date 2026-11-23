package cl.skinmarket.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.skinmarket.app.data.model.Product
import cl.skinmarket.app.ui.theme.Violet
import cl.skinmarket.app.util.money
import coil3.compose.AsyncImage

@Composable
fun PageHeading(eyebrow: String, title: String, subtitle: String = "") {
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            eyebrow.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        if (subtitle.isNotBlank())
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
    }
}

@Composable
fun EmptyState(
    title: String,
    description: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            Icons.Outlined.Inventory2,
            null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp),
        )
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(description, style = MaterialTheme.typography.bodyMedium)
        if (action != null) Button(onClick = onAction) { Text(action) }
    }
}

@Composable
fun ProductTile(
    product: Product,
    currency: String,
    imageUrl: String,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    busy: Boolean = false,
) {
    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            Modifier.fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Violet.copy(alpha = .12f), Color.Transparent))
                )
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = product.name,
                modifier = Modifier.fillMaxWidth().height(112.dp).padding(12.dp),
            )
            if (product.featured) {
                Icon(
                    Icons.Outlined.Star,
                    contentDescription = "Skin destacada",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(20.dp),
                )
            }
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                product.weapon,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                product.finish.ifBlank { product.name },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val rarityColor =
                    runCatching { Color(android.graphics.Color.parseColor(product.color)) }
                        .getOrDefault(Violet)
                Box(
                    Modifier.size(8.dp)
                        .background(rarityColor, androidx.compose.foundation.shape.CircleShape)
                )
                Text(
                    product.rarity,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(money(product.price, currency), fontWeight = FontWeight.Bold)
            Text(
                when (product.stock) {
                    0 -> "Sin stock"
                    1 -> "1 disponible"
                    else -> "${product.stock} disponibles"
                },
                style = MaterialTheme.typography.labelSmall,
            )
            FilledTonalButton(
                onClick = onAdd,
                enabled = product.stock > 0 && !busy,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Outlined.AddShoppingCart, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Añadir", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    error: String? = null,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error != null,
        supportingText =
            if (error != null) {
                { Text(error) }
            } else null,
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
fun Choice(
    label: String,
    value: String,
    values: List<String>,
    labels: Map<String, String> = emptyMap(),
    onChange: (String) -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            values.forEach { choice ->
                FilterChip(
                    selected = value == choice,
                    onClick = { onChange(choice) },
                    label = { Text(labels[choice] ?: choice) },
                )
            }
        }
    }
}
