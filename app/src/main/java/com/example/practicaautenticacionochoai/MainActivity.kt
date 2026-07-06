package com.example.practicaautenticacionochoai

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    private var auth: FirebaseAuth? = null
    private lateinit var title: TextView
    private lateinit var message: TextView
    private lateinit var email: EditText
    private lateinit var password: EditText
    private lateinit var confirmPassword: EditText
    private lateinit var primaryButton: Button
    private lateinit var secondaryButton: Button
    private lateinit var progress: ProgressBar
    private var registerMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        title = findViewById(R.id.title)
        message = findViewById(R.id.message)
        email = findViewById(R.id.email)
        password = findViewById(R.id.password)
        confirmPassword = findViewById(R.id.confirmPassword)
        primaryButton = findViewById(R.id.primaryButton)
        secondaryButton = findViewById(R.id.secondaryButton)
        progress = findViewById(R.id.progress)

        auth = if (FirebaseApp.initializeApp(this) != null) FirebaseAuth.getInstance() else null
        primaryButton.setOnClickListener { submit() }
        secondaryButton.setOnClickListener { toggleMode() }
        showCurrentState()
    }

    private fun showCurrentState() {
        val user = auth?.currentUser
        if (user != null) {
            title.text = getString(R.string.welcome)
            message.text = getString(R.string.session_message, user.email ?: "")
            email.visibility = View.GONE
            password.visibility = View.GONE
            confirmPassword.visibility = View.GONE
            primaryButton.text = getString(R.string.sign_out)
            secondaryButton.visibility = View.GONE
            primaryButton.setOnClickListener {
                auth?.signOut()
                primaryButton.setOnClickListener { submit() }
                registerMode = false
                showCurrentState()
            }
            return
        }

        email.visibility = View.VISIBLE
        password.visibility = View.VISIBLE
        secondaryButton.visibility = View.VISIBLE
        primaryButton.setOnClickListener { submit() }
        renderForm()
        if (auth == null) {
            message.text = getString(R.string.firebase_missing)
        }
    }

    private fun toggleMode() {
        registerMode = !registerMode
        renderForm()
    }

    private fun renderForm() {
        title.text = getString(if (registerMode) R.string.create_account else R.string.sign_in)
        message.text = getString(if (registerMode) R.string.register_hint else R.string.login_hint)
        confirmPassword.visibility = if (registerMode) View.VISIBLE else View.GONE
        primaryButton.text = getString(if (registerMode) R.string.register else R.string.enter)
        secondaryButton.text = getString(if (registerMode) R.string.have_account else R.string.need_account)
    }

    private fun submit() {
        val firebaseAuth = auth ?: run {
            Toast.makeText(this, R.string.firebase_missing_short, Toast.LENGTH_LONG).show()
            return
        }
        val emailValue = email.text.toString().trim()
        val passwordValue = password.text.toString()

        if (!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) {
            email.error = getString(R.string.invalid_email)
            return
        }
        if (passwordValue.length < 6) {
            password.error = getString(R.string.short_password)
            return
        }
        if (registerMode && passwordValue != confirmPassword.text.toString()) {
            confirmPassword.error = getString(R.string.passwords_differ)
            return
        }

        setLoading(true)
        val task = if (registerMode) {
            firebaseAuth.createUserWithEmailAndPassword(emailValue, passwordValue)
        } else {
            firebaseAuth.signInWithEmailAndPassword(emailValue, passwordValue)
        }
        task.addOnCompleteListener { result ->
            setLoading(false)
            if (result.isSuccessful) {
                Toast.makeText(this, if (registerMode) R.string.account_created else R.string.login_success, Toast.LENGTH_SHORT).show()
                showCurrentState()
            } else {
                message.text = result.exception?.localizedMessage ?: getString(R.string.auth_error)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        primaryButton.isEnabled = !loading
        secondaryButton.isEnabled = !loading
    }
}
