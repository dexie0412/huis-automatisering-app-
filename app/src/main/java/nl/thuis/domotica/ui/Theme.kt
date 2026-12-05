package nl.thuis.domotica.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Light = lightColorScheme(
    primary = Color(0xFF1F6F5C), onPrimary = Color.White,
    primaryContainer = Color(0xFFA6F2DA), onPrimaryContainer = Color(0xFF002019),
    secondary = Color(0xFF4B635B), tertiary = Color(0xFFC88A12),
    tertiaryContainer = Color(0xFFFFDEA6),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF8AD6BE), onPrimary = Color(0xFF00382D),
    primaryContainer = Color(0xFF005142), onPrimaryContainer = Color(0xFFA6F2DA),
    secondary = Color(0xFFB2CCC2), tertiary = Color(0xFFF6BD4A),
    tertiaryContainer = Color(0xFF5C4200),
)

@Composable
fun ThuisTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

/** Kleur van een tegel die "aan" staat: warm geel voor lampen, anders de primaire kleur. */
@Composable
fun activeContainer(light: Boolean): Color =
    if (light) (if (isSystemInDarkTheme()) Color(0xFF5C4600) else Color(0xFFFFE29A)) else MaterialTheme.colorScheme.primaryContainer

@Composable
fun activeContent(light: Boolean): Color =
    if (light) (if (isSystemInDarkTheme()) Color(0xFFFFE29A) else Color(0xFF261A00)) else MaterialTheme.colorScheme.onPrimaryContainer
