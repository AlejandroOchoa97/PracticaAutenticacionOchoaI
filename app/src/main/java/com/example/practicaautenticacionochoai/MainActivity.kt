package com.example.practicaautenticacionochoai

import android.os.Bundle
import android.graphics.BitmapFactory
import android.util.Patterns
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.net.URL

class MainActivity : ComponentActivity() {
    private var auth: FirebaseAuth? = null
    private var database: FirebaseFirestore? = null
    private var artistsListener: ListenerRegistration? = null
    private lateinit var title: TextView
    private lateinit var message: TextView
    private lateinit var email: EditText
    private lateinit var password: EditText
    private lateinit var confirmPassword: EditText
    private lateinit var primaryButton: Button
    private lateinit var secondaryButton: Button
    private lateinit var progress: ProgressBar
    private lateinit var artistSection: LinearLayout
    private lateinit var artistName: EditText
    private lateinit var artistDescription: EditText
    private lateinit var artistImage: EditText
    private lateinit var artistContainer: LinearLayout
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
        artistSection = findViewById(R.id.artistSection)
        artistName = findViewById(R.id.artistName)
        artistDescription = findViewById(R.id.artistDescription)
        artistImage = findViewById(R.id.artistImage)
        artistContainer = findViewById(R.id.artistContainer)

        auth = if (FirebaseApp.initializeApp(this) != null) FirebaseAuth.getInstance() else null
        database = if (auth != null) FirebaseFirestore.getInstance() else null
        findViewById<Button>(R.id.addArtistButton).setOnClickListener { addArtist() }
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
            artistSection.visibility = View.VISIBLE
            primaryButton.text = getString(R.string.sign_out)
            secondaryButton.visibility = View.GONE
            primaryButton.setOnClickListener {
                auth?.signOut()
                artistsListener?.remove()
                primaryButton.setOnClickListener { submit() }
                registerMode = false
                showCurrentState()
            }
            listenToArtists()
            return
        }

        artistSection.visibility = View.GONE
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

    private fun addArtist() {
        val name = artistName.text.toString().trim()
        if (name.isEmpty()) {
            artistName.error = getString(R.string.artist_name_required)
            return
        }
        val artist = Artist(
            name = name,
            description = artistDescription.text.toString().trim(),
            image = artistImage.text.toString().trim()
        )
        database?.collection("artists")?.add(artist)
            ?.addOnSuccessListener {
                artistName.text.clear()
                artistDescription.text.clear()
                artistImage.text.clear()
                Toast.makeText(this, R.string.artist_added, Toast.LENGTH_SHORT).show()
            }
            ?.addOnFailureListener { message.text = it.localizedMessage }
    }

    private fun listenToArtists() {
        artistsListener?.remove()
        artistsListener = database?.collection("artists")
            ?.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    message.text = error.localizedMessage
                    return@addSnapshotListener
                }
                val artists = snapshot?.documents?.mapNotNull { it.toObject(Artist::class.java) }.orEmpty()
                renderArtists(artists)
            }
    }

    private fun renderArtists(artists: List<Artist>) {
        artistContainer.removeAllViews()
        if (artists.isEmpty()) {
            artistContainer.addView(TextView(this).apply {
                text = getString(R.string.no_artists)
                setPadding(8, 24, 8, 24)
            })
            return
        }
        artists.forEach { artist ->
            artistContainer.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 16, 0, 16)
                val photo = ImageView(this@MainActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(160, 160)
                    setImageResource(R.drawable.ic_artist)
                }
                addView(photo)
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(24, 0, 0, 0)
                    addView(TextView(this@MainActivity).apply {
                        text = artist.name
                        textSize = 18f
                        setTextColor(0xFF152238.toInt())
                    })
                    addView(TextView(this@MainActivity).apply { text = artist.description })
                }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                loadImage(artist.image, photo)
            })
        }
    }

    private fun loadImage(url: String, target: ImageView) {
        if (url.isBlank()) return
        Thread {
            runCatching { BitmapFactory.decodeStream(URL(url).openStream()) }
                .getOrNull()?.let { bitmap -> runOnUiThread { target.setImageBitmap(bitmap) } }
        }.start()
    }

    override fun onDestroy() {
        artistsListener?.remove()
        super.onDestroy()
    }
}
