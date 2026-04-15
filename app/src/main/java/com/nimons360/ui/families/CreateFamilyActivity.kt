package com.nimons360.ui.families

//import android.content.Intent
import android.os.Bundle
//import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
//import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.nimons360.databinding.ActivityCreateFamilyBinding
import com.bumptech.glide.Glide
//import com.nimons360.data.model.family.CreateFamilyRequest
//import com.nimons360.data.remote.RetrofitClient
//import kotlinx.coroutines.launch

class CreateFamilyActivity: AppCompatActivity() {
    private lateinit var binding: ActivityCreateFamilyBinding
    private var selectedUrl: String?=null

    private val familyIcons=listOf(
        "https://mad.labpro.hmif.dev/assets/family_icon_1.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_2.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_3.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_4.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_5.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_6.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_7.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_8.png"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding= ActivityCreateFamilyBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupRecyclerView()
        binding.cancelBtn.setOnClickListener { finish() }
        binding.btnCreate.setOnClickListener {
            val name=binding.etFamilyName.editText?.text.toString()
            if (name.isEmpty()){
                Toast.makeText(this,"Nama family tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedUrl==null){
                Toast.makeText(this,"Pilih icon terlebih dahulu",Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
//            createFamilyBe(name,selectedUrl!!)
        }
    }

    private fun setupRecyclerView(){
        val adapter=IconAdapter(familyIcons){url->
            selectedUrl=url
            Glide.with(this).load(url).into(binding.iconPreview)
        }

        binding.rvIconPicker.apply {
            layoutManager=GridLayoutManager(this@CreateFamilyActivity,5)
            this.adapter=adapter
        }
    }

//    private fun createFamilyBe(name:String,iconUrl:String){
//        val token="Bearer ${getSavedToken()}"
//        val request= CreateFamilyRequest(name,iconUrl)
//        lifecycleScope.launch {
//            try {
//                val response= RetrofitClient.instance.createFamily(token,request)
//                if (response.isSuccessful && response.body()!=null){
//                    val familyData=response.body()!!.data
//                    Toast.makeText(this@CreateFamilyActivity,"Family ${familyData.name} Created!", Toast.LENGTH_SHORT).show()
//                    val intent = Intent(this@CreateFamilyActivity,DetailFamilyActivity::class.java)
//                    intent.putExtra("FAMILY_ID",familyData.id)
//                    startActivity(intent)
//                    finish()
//                } else {
//                    val errorMsg=response.errorBody()?.string() ?: "Gagal membuat family"
//                    Log.e("API_ERROR",errorMsg)
//                    Toast.makeText(this@CreateFamilyActivity, "Error: $errorMsg", Toast.LENGTH_SHORT).show()
//                }
//            } catch (e: Exception){
//                Log.e("NETWORK_ERROR",e.message.toString())
//                Toast.makeText(this@CreateFamilyActivity,"Koneksi bermasalah", Toast.LENGTH_SHORT).show()
//            }
//        }
//    }
}