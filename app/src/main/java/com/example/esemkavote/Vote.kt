package com.example.esemkavote

import android.app.Activity
import android.content.Context
import android.content.LocusId
import android.graphics.BitmapFactory
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.lang.StringBuilder
import java.net.HttpURLConnection
import java.net.URL

class Vote : AppCompatActivity() {
    private var filtered = JSONArray()
    private var originaldata = JSONArray()
    private lateinit var adapter: VoteAdapter
    private val itemList = mutableListOf<String>()
    private lateinit var spinner: Spinner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vote)

        refresh()
        val currenttext = findViewById<TextView>(R.id.tv_currentvote)
        currenttext.visibility = View.INVISIBLE

        spinner = findViewById(R.id.spinner)

        val btnvote = findViewById<Button>(R.id.btn_vote)
        btnvote.visibility = View.INVISIBLE
        setupSearch()

        Thread {
            fetchData("http://10.0.2.2:5000/api/voting-candidates/1")
        }.start()
    }

    private fun fetchData(apiURL: String) {
        val connector = URL(apiURL).openConnection() as HttpURLConnection
        connector.requestMethod = "GET"
        connector.connectTimeout = 5000
        connector.readTimeout = 5000

        val responseCode = connector.responseCode
        if(responseCode == HttpURLConnection.HTTP_OK) {
            val inputStream = BufferedReader(InputStreamReader(connector.inputStream))
            val response = StringBuilder()
            var line: String?

            while (inputStream.readLine().also { line = it } != null) {
                response.append(line)
            }
            inputStream.close()

            val jsonArray = JSONArray(response.toString())
            for(i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                itemList.add(obj.getString("name"))
            }

            runOnUiThread {
                val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, itemList)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinner.adapter = adapter




                spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                        val selectedName = parent?.getItemAtPosition(position) as String

                        val filteredData = JSONArray()
                        for (i in 0 until originaldata.length()) {
                            val kandidat = originaldata.getJSONObject(i)
                            if (kandidat.getString("name") == selectedName) {
                                filteredData.put(kandidat)
                                break
                            }
                        }

                        filtered = filteredData
                        val recyclerView = findViewById<RecyclerView>(R.id.rv_vote)
                        val adapter = VoteAdapter(this@Vote, filtered, this@Vote)
                        recyclerView.adapter = adapter
                    }

                    override fun onNothingSelected(p0: AdapterView<*>?) {
                    }

                }

            }
        }
    }

    private fun setupSearch() {
        val searchBar = findViewById<TextView>(R.id.et_search)
        searchBar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

            }

            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {
                filterData(p0.toString())
            }

            override fun afterTextChanged(p0: Editable?) {

            }

        })
    }

    private fun filterData(query: String) {
        val filteredData = JSONArray()

        for(i in 0 until originaldata.length()) {
            val item = originaldata.getJSONObject(i)
            if (item.getString("name").contains(query, ignoreCase = true)) {
                filteredData.put(item)
            }
        }
        filtered = filteredData
        val recyclerView = findViewById<RecyclerView>(R.id.rv_vote)
        val adapter = VoteAdapter(this, filtered, Vote())
        recyclerView.adapter = adapter
    }

    private fun refresh() {
        GlobalScope.launch(Dispatchers.IO) {
            val recyclerView = findViewById<RecyclerView>(R.id.rv_vote)
            val id = 1
            val connector = URL("http://10.0.2.2:5000/api/voting-candidates/${id}").openConnection() as HttpURLConnection
            val data = connector.inputStream.bufferedReader().readText()
            val response = JSONArray(data)

            filtered = response
            originaldata = response

            GlobalScope.launch(Dispatchers.Main) {
                adapter = VoteAdapter(this@Vote, filtered, Vote())
                recyclerView.adapter = adapter
                recyclerView.layoutManager = LinearLayoutManager(this@Vote)
            }
        }
    }

    class VoteAdapter(val context: Context, val dataVote: JSONArray, val vote: Vote): RecyclerView.Adapter<VoteAdapter.VoteViewHolder>() {
        private val sortedDataVote: JSONArray =  JSONArray(
            (0 until dataVote.length())
                .map { dataVote.getJSONObject(it) }
                .sortedByDescending { it.getString("name") }
        )
        inner class VoteViewHolder(itemView: View, val vote: Vote): RecyclerView.ViewHolder(itemView) {
            fun bind(data : JSONObject) {
                val namatext = itemView.findViewById<TextView>(R.id.tv_nama)
                val jabtext = itemView.findViewById<TextView>(R.id.tv_jabatan)
                val ImageView = itemView.findViewById<ImageView>(R.id.img_emp)
                val activity = context as Activity
                val currenttext = activity.findViewById<TextView>(R.id.tv_currentvote)
                val btnvote = activity.findViewById<Button>(R.id.btn_vote)

                ImageView.setOnClickListener {

                    currenttext.visibility = View.VISIBLE
                    currenttext.text = "Currently Voting: ${namatext.text}"
                    btnvote.visibility = View.VISIBLE

                }
                btnvote.setOnClickListener {
                    GlobalScope.launch(Dispatchers.IO) {

                        val sharedPreferences = itemView.context.getSharedPreferences("user_preferences", MODE_PRIVATE)
                        val employeeid = sharedPreferences.getInt("id", 0)
                        val connector = URL("http://10.0.2.2:5000/api/vote/2").openConnection() as HttpURLConnection
                        val save = JSONObject()
                        save.put("votedCandidateID", data.getInt("voting_candidate_id"))
                        save.put("employeeID",employeeid)
                        connector.requestMethod = "POST"

                        connector.setRequestProperty("Content-Type", "application/json")
                        connector.outputStream.write(save.toString().toByteArray())
                        val responsCode = connector.responseCode

                        GlobalScope.launch(Dispatchers.Main) {
                            if(responsCode == HttpURLConnection.HTTP_OK) {
                                Toast.makeText(itemView.context, "Success Vote", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                namatext.text = data.getString("name")
                jabtext.text = data.getString("division")
                val baseURL = "http://10.0.2.2:5000/images/"
                val imageurl = baseURL + data.getString("photo")
                loadImage(imageurl, ImageView)
            }

            private fun loadImage(url: String, ImageView: ImageView) {
                GlobalScope.launch(Dispatchers.IO) {
                    try {
                        val connector = URL(url).openConnection() as HttpURLConnection
                        connector.doInput = true
                        val inputStream = connector.inputStream
                        val bitmapFactory = BitmapFactory.decodeStream(inputStream)

                        withContext(Dispatchers.Main) {
                            ImageView.setImageBitmap(bitmapFactory)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }



        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int,
        ): VoteAdapter.VoteViewHolder {
            val Layout = LayoutInflater.from(parent.context).inflate(R.layout.item_vote, parent, false)
            val View = VoteViewHolder(Layout, vote)
            return View
        }

        override fun onBindViewHolder(holder: VoteViewHolder, position: Int) {
            val data = sortedDataVote.getJSONObject(position)
            holder.bind(data)
        }

        override fun getItemCount(): Int {
            return sortedDataVote.length()
        }
    }
}