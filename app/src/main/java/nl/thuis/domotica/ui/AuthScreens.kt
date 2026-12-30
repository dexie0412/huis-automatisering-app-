package nl.thuis.domotica.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.thuis.domotica.HomeViewModel
import nl.thuis.domotica.R

private enum class AuthPage { WELCOME, REGISTER, LOGIN }

private val brand = listOf(Color(0xFF15584A), Color(0xFF1F6F5C), Color(0xFF3FA58A))

/** Welkom, inloggen en account aanmaken. Wordt getoond zolang je niet bent ingelogd. */
@Composable
fun AuthFlow(vm: HomeViewModel) {
    var page by rememberSaveable { mutableStateOf(if (vm.account != null) AuthPage.LOGIN else AuthPage.WELCOME) }
    if (page != AuthPage.WELCOME) BackHandler { page = AuthPage.WELCOME }

    AnimatedContent(page, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "auth") { p ->
        when (p) {
            AuthPage.WELCOME -> Welcome(
                hasAccount = vm.account != null,
                onRegister = { page = AuthPage.REGISTER },
                onLogin = { page = AuthPage.LOGIN },
            )
            AuthPage.REGISTER -> Register(vm, onBack = { page = AuthPage.WELCOME }, onLogin = { page = AuthPage.LOGIN })
            AuthPage.LOGIN -> Login(vm, onBack = { page = AuthPage.WELCOME }, onRegister = { page = AuthPage.REGISTER })
        }
    }
}

@Composable
private fun Welcome(hasAccount: Boolean, onRegister: () -> Unit, onLogin: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(brand))) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(56.dp))
            Box(
                Modifier.size(124.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.ic_launcher_fg), null, Modifier.size(150.dp))
            }
            Spacer(Modifier.height(28.dp))
            Text("Welkom bij Thuis", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(
                "Je hele huis in één app", color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(36.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Feature("💡", "Lampen en stekkers", "Philips Hue, Govee, Shelly en meer")
                Feature("☀️", "Zonnepanelen", "Zie wat SolarEdge nu opwekt")
                Feature("🌤️", "Het weer bij jou thuis", "Per uur en voor de komende dagen")
                Feature("✨", "Scènes", "Meerdere apparaten met één tik")
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = if (hasAccount) onLogin else onRegister,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = brand[1]),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(if (hasAccount) "Inloggen" else "Account aanmaken", style = MaterialTheme.typography.titleMedium) }
            TextButton(onClick = if (hasAccount) onRegister else onLogin, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)) {
                Text(if (hasAccount) "Nieuw account aanmaken" else "Ik heb al een account", color = Color.White)
            }
        }
    }
}

@Composable
private fun Feature(emoji: String, title: String, text: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.12f)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 22.sp)
        }
        Column(Modifier.padding(start = 14.dp)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
            Text(text, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AuthScaffold(title: String, subtitle: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())) {
            IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Terug") }
            Column(Modifier.padding(horizontal = 24.dp)) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(Brush.linearGradient(brand)),
                    contentAlignment = Alignment.Center,
                ) { Image(painterResource(R.drawable.ic_launcher_fg), null, Modifier.size(80.dp)) }
                Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 20.dp))
                Text(
                    subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 24.dp),
                )
                content()
            }
        }
    }
}

@Composable
private fun Field(
    value: String, onValue: (String) -> Unit, label: String, icon: ImageVector,
    password: Boolean = false, keyboard: KeyboardType = KeyboardType.Text, last: Boolean = false, onDone: () -> Unit = {},
    hint: String? = null,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value, onValue, label = { Text(label) }, singleLine = true,
        leadingIcon = { Icon(icon, null) },
        trailingIcon = if (password) ({
            IconButton(onClick = { visible = !visible }) {
                Icon(if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (visible) "Verberg wachtwoord" else "Toon wachtwoord")
            }
        }) else null,
        supportingText = hint?.let { { Text(it) } },
        visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (password) KeyboardType.Password else keyboard,
            imeAction = if (last) ImeAction.Done else ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
    )
}

@Composable
private fun Register(vm: HomeViewModel, onBack: () -> Unit, onLogin: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var replace by remember { mutableStateOf(false) }

    fun submit() {
        if (vm.account != null && !replace) { replace = true; return }
        error = vm.register(name, email, pw, pw2)
    }

    AuthScaffold("Account aanmaken", "Je account wordt veilig op deze telefoon bewaard.", onBack) {
        Field(name, { name = it }, "Naam", Icons.Filled.Person)
        Field(email, { email = it }, "E-mailadres", Icons.Filled.Email, keyboard = KeyboardType.Email)
        Field(pw, { pw = it }, "Wachtwoord", Icons.Filled.Lock, password = true, hint = "Minstens 8 tekens")
        Field(pw2, { pw2 = it }, "Herhaal wachtwoord", Icons.Filled.Lock, password = true, last = true, onDone = ::submit)
        PasswordStrength(pw)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
        Button(onClick = ::submit, modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(54.dp)) { Text("Account aanmaken") }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("Heb je al een account?", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onLogin) { Text("Inloggen") }
        }
    }

    if (replace) {
        AlertDialog(
            onDismissRequest = { replace = false },
            title = { Text("Bestaand account vervangen?") },
            text = { Text("Op deze telefoon staat al een account (${vm.account?.email}). Het nieuwe account vervangt het oude; je apparaten en instellingen blijven bewaard.") },
            confirmButton = { TextButton(onClick = { error = vm.register(name, email, pw, pw2); if (error != null) replace = false }) { Text("Vervangen") } },
            dismissButton = { TextButton(onClick = { replace = false }) { Text("Annuleren") } },
        )
    }
}

@Composable
private fun PasswordStrength(pw: String) {
    if (pw.isEmpty()) return
    val score = listOf(pw.length >= 8, pw.length >= 12, pw.any(Char::isDigit), pw.any(Char::isUpperCase) && pw.any(Char::isLowerCase), pw.any { !it.isLetterOrDigit() }).count { it }
    val (label, color) = when {
        pw.length < 8 -> "Te kort" to MaterialTheme.colorScheme.error
        score <= 2 -> "Zwak" to Color(0xFFE0782A)
        score <= 3 -> "Redelijk" to Color(0xFFC9A400)
        else -> "Sterk" to Color(0xFF2E9D5B)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(4) { i ->
            Box(
                Modifier.weight(1f).height(5.dp).padding(end = 4.dp).clip(RoundedCornerShape(3.dp))
                    .background(if (i < (score - 1).coerceIn(if (pw.length < 8) 0 else 1, 4)) color else MaterialTheme.colorScheme.outlineVariant),
            )
        }
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 8.dp).width(64.dp))
    }
}

@Composable
private fun Login(vm: HomeViewModel, onBack: () -> Unit, onRegister: () -> Unit) {
    val account = vm.account
    var email by rememberSaveable { mutableStateOf(account?.email ?: "") }
    var pw by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var forgot by remember { mutableStateOf(false) }

    fun submit() {
        error = when {
            account == null -> "Er staat nog geen account op deze telefoon. Maak eerst een account aan."
            vm.login(email, pw) -> null
            else -> "E-mailadres of wachtwoord klopt niet"
        }
    }

    AuthScaffold(
        if (account != null) "Welkom terug, ${account.name.substringBefore(' ')}" else "Inloggen",
        "Log in om je huis te bedienen.", onBack,
    ) {
        Field(email, { email = it }, "E-mailadres", Icons.Filled.Email, keyboard = KeyboardType.Email)
        Field(pw, { pw = it }, "Wachtwoord", Icons.Filled.Lock, password = true, last = true, onDone = ::submit)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { forgot = true }) { Text("Wachtwoord vergeten?") }
        }
        Button(onClick = ::submit, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(54.dp)) { Text("Inloggen") }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("Nog geen account?", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onRegister) { Text("Account aanmaken") }
        }
    }

    if (forgot) {
        AlertDialog(
            onDismissRequest = { forgot = false },
            title = { Text("Wachtwoord vergeten") },
            text = {
                Text(
                    "Je account staat alleen op deze telefoon, dus je wachtwoord kan niet per e-mail worden hersteld.\n\n" +
                        "Je kunt de app wel opnieuw instellen. Je account, apparaten, koppelingen en scènes worden dan gewist en je begint opnieuw.",
                )
            },
            confirmButton = { TextButton(onClick = { forgot = false; vm.resetAll() }) { Text("Opnieuw instellen", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { forgot = false }) { Text("Annuleren") } },
        )
    }
}
