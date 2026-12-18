package com.safecampus.dut.ui.screens

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.safecampus.dut.ui.components.HSpace
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import com.safecampus.dut.ui.components.HeroHeader
import com.safecampus.dut.ui.theme.SosRedDark
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import com.safecampus.dut.ui.components.AppChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safecampus.dut.AppContainer
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.data.repo.AuthResult
import com.safecampus.dut.data.repo.Registration
import com.safecampus.dut.data.repo.SeedData
import com.safecampus.dut.ui.appViewModel
import com.safecampus.dut.ui.components.Dropdown
import com.safecampus.dut.ui.components.VSpace
import com.safecampus.dut.ui.theme.Safe
import com.safecampus.dut.ui.theme.SosRed
import com.safecampus.dut.util.Validation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class AuthViewModel(private val c: AppContainer) : ViewModel() {
    val busy = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    fun login(email: String, password: String) = run { c.auth.login(email, password) }
    fun register(r: Registration) = run { c.auth.register(r) }

    private fun run(block: suspend () -> AuthResult) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            error.value = null
            when (val result = block()) {
                is AuthResult.Success -> c.session.signIn(result.user)
                is AuthResult.Failure -> error.value = result.message
            }
            busy.value = false
        }
    }
}

@Composable
private fun AuthHeader(title: String, subtitle: String) {
    HeroHeader {
        Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
            Box(
                Modifier.size(60.dp).clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFF5A5D), SosRedDark))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Shield, null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
            VSpace(18.dp)
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            VSpace(6.dp)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.78f))
        }
    }
}

@Composable
fun PasswordField(state: TextFieldState, label: String, imeAction: ImeAction, onDone: () -> Unit = {}, error: String? = null) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedSecureTextField(
        state = state,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Filled.Lock, null) },
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (visible) "Hide password" else "Show password")
            }
        },
        textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        onKeyboardAction = { onDone() },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun LoginScreen(onRegister: () -> Unit) {
    val vm = appViewModel { AuthViewModel(it) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }
    val passwordState = rememberTextFieldState()
    fun password() = passwordState.text.toString()
    val focus = LocalFocusManager.current

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).imePadding()) {
        AuthHeader("SafeCampus DUT", "Real-time security alerts and help, wherever you are on campus.")
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Sign in", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = email, onValueChange = { email = it }, label = { Text("Email") },
                leadingIcon = { Icon(Icons.Filled.Email, null) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            PasswordField(passwordState, "Password", ImeAction.Go, onDone = { focus.clearFocus(); vm.login(email, password()) })
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { focus.clearFocus(); vm.login(email, password()) }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary) else Text("Sign in")
            }
            OutlinedButton(onClick = onRegister, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Create an account") }

            VSpace(8.dp)
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Column(Modifier.padding(14.dp)) {
                    Text("Try the demo accounts", style = MaterialTheme.typography.labelLarge)
                    VSpace(6.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { email = SeedData.STUDENT_EMAIL; passwordState.setTextAndPlaceCursorAtEnd(SeedData.STUDENT_PASSWORD); vm.login(email, password()) },
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.weight(1f),
                        ) { Icon(Icons.Filled.School, null, Modifier.size(18.dp)); HSpace(6.dp); Text("Student") }
                        FilledTonalButton(
                            onClick = { email = SeedData.OFFICER_EMAIL; passwordState.setTextAndPlaceCursorAtEnd(SeedData.OFFICER_PASSWORD); vm.login(email, password()) },
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.weight(1f),
                        ) { Icon(Icons.Filled.LocalPolice, null, Modifier.size(18.dp)); HSpace(6.dp); Text("Officer") }
                    }
                }
            }
        }
    }
}

@Composable
fun RegisterScreen(onBack: () -> Unit) {
    val vm = appViewModel { AuthViewModel(it) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var number by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var campus by rememberSaveable { mutableStateOf<String?>(null) }
    var role by rememberSaveable { mutableStateOf(Role.STUDENT) }
    var code by rememberSaveable { mutableStateOf("") }
    val passwordState = rememberTextFieldState()
    val confirmState = rememberTextFieldState()
    val password = passwordState.text.toString()
    val confirm = confirmState.text.toString()
    var tried by rememberSaveable { mutableStateOf(false) }

    fun err(v: String?) = if (tried) v else null
    val confirmError = if (tried && confirm != password) "Passwords don't match" else null

    fun submit() {
        tried = true
        if (confirm != password) return
        vm.register(Registration(name, email, number, phone, campus.orEmpty(), role, password, code))
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()) {
        Box {
            AuthHeader("Create your account", "Use your DUT details so Security can reach you quickly in an emergency.")
            IconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(4.dp).align(Alignment.TopEnd)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
        }
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("I am a", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Role.entries.forEach { r -> AppChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) }) }
            }
            OutlinedTextField(name, { name = it }, label = { Text("Full name") }, singleLine = true, isError = err(Validation.name(name)) != null, supportingText = err(Validation.name(name))?.let { { Text(it) } }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), isError = err(Validation.email(email)) != null, supportingText = err(Validation.email(email))?.let { { Text(it) } }, modifier = Modifier.fillMaxWidth())
            val numberError = err(Validation.studentNumber(number, staff = role != Role.STUDENT))
            OutlinedTextField(number, { number = it.filter(Char::isDigit) }, label = { Text(if (role == Role.STUDENT) "Student number" else "Staff number") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = numberError != null, supportingText = numberError?.let { { Text(it) } }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("Cell phone number") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), isError = err(Validation.phone(phone)) != null, supportingText = err(Validation.phone(phone))?.let { { Text(it) } } ?: { Text("Security will call this number if you press SOS") }, modifier = Modifier.fillMaxWidth())
            Dropdown("Home campus", campus, Campuses.names, { it }, { campus = it }, Modifier.fillMaxWidth())
            if (role == Role.SECURITY) {
                OutlinedTextField(code, { code = it }, label = { Text("Officer access code") }, singleLine = true, supportingText = { Text("Issued by Protection Services") }, modifier = Modifier.fillMaxWidth())
            }
            PasswordField(passwordState, "Password", ImeAction.Next, error = err(Validation.password(password)))
            val strength = Validation.passwordStrength(password)
            if (password.isNotEmpty()) {
                LinearProgressIndicator(
                    progress = { strength / 4f },
                    color = when (strength) { 0, 1 -> SosRed; 2 -> Color(0xFFF2A93B); else -> Safe },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                )
                Text(listOf("Very weak", "Weak", "Fair", "Good", "Strong")[strength], style = MaterialTheme.typography.labelSmall)
            }
            PasswordField(confirmState, "Confirm password", ImeAction.Done, onDone = ::submit, error = confirmError)
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
            Button(onClick = ::submit, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary) else Text("Create account")
            }
            Text("Your details are stored on this phone, and your password is never stored in plain text.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
