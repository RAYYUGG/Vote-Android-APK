package com.example.esemkavote

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val email = findViewById<TextView>(R.id.et_email)
        val password = findViewById<TextView>(R.id.et_pass)

        val emailtext = email.text.toString()
        val passtext = password.text.toString()

        val btnlog = findViewById<Button>(R.id.btn_login)
        btnlog.setOnClickListener {
            if(email.text.isNullOrEmpty() || password.text.isNullOrEmpty()) {
                Toast.makeText(this, "All input must be fill", Toast.LENGTH_SHORT).show()
            } else {
                GlobalScope.launch(Dispatchers.IO) {
                    val connector =
                        URL("http://10.0.2.2:5000/api/auth").openConnection() as HttpURLConnection
                    connector.requestMethod = "POST"
                    val save = JSONObject()
                    save.put("email", email.text.toString())
                    save.put("password", password.text.toString())

                    connector.setRequestProperty("Content-Type", "application/json")
                    connector.outputStream.write(save.toString().toByteArray())

                    val responsCode = connector.responseCode

                    GlobalScope.launch(Dispatchers.Main) {
                        if (responsCode == HttpURLConnection.HTTP_OK) {
                            val response = connector.inputStream.bufferedReader().readText()
                            val JSONResponse = JSONObject(response)

                            val userID = JSONResponse.getInt("id")

                            val sharedPreferences = getSharedPreferences("user_references", MODE_PRIVATE)
                            val editor = sharedPreferences.edit()
                            editor.putInt("id", userID)
                            editor.apply()
                            Toast.makeText(this@MainActivity, "Success Login", Toast.LENGTH_SHORT).show()
                            val intent = Intent(this@MainActivity, Vote::class.java)
                            startActivity(intent)
                        } else {
                            Toast.makeText(this@MainActivity, "Unsuccesfull Login", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }
}