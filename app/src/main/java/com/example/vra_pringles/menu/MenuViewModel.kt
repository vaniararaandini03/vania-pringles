package com.example.vra_pringles.menu

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.vra_pringles.data.api.SupabaseApiClient
import com.example.vra_pringles.data.model.MenuModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MenuViewModel(application: Application) : AndroidViewModel(application) {

    private val _menuList = MutableLiveData<List<MenuModel>>()
    val menuList: LiveData<List<MenuModel>> = _menuList

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private var fullCacheList: MutableList<MenuModel> = mutableListOf()

    init {
        fullCacheList = loadLocalCache()
        _menuList.value = fullCacheList
        fetchMenusFromSupabase()
    }

    fun fetchMenusFromSupabase() {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val remoteData = SupabaseApiClient.apiService.getMenus()
                if (remoteData.isNotEmpty()) {
                    fullCacheList = remoteData.toMutableList()
                    saveLocalCache(fullCacheList)
                    _menuList.postValue(fullCacheList)
                }
            } catch (_: Exception) {
                // Fallback otomatis ke cache lokal jika offline
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun filterMenus(query: String) {
        val keyword = query.trim().lowercase()
        _menuList.value = if (keyword.isEmpty()) {
            fullCacheList
        } else {
            fullCacheList.filter {
                it.nama_menu.lowercase().contains(keyword) || it.kategori.lowercase().contains(keyword)
            }
        }
    }

    private fun saveLocalCache(list: List<MenuModel>) {
        val pref = getApplication<Application>().getSharedPreferences("kafe_jambang_menu_cache", Context.MODE_PRIVATE)
        pref.edit().putString("cached_menus", Gson().toJson(list)).apply()
    }

    private fun loadLocalCache(): MutableList<MenuModel> {
        val pref = getApplication<Application>().getSharedPreferences("kafe_jambang_menu_cache", Context.MODE_PRIVATE)
        val json = pref.getString("cached_menus", null)
        return if (!json.isNullOrEmpty()) {
            try {
                val type = object : TypeToken<MutableList<MenuModel>>() {}.type
                Gson().fromJson(json, type) ?: defaultMenus()
            } catch (_: Exception) {
                defaultMenus()
            }
        } else defaultMenus()
    }

    private fun defaultMenus(): MutableList<MenuModel> = mutableListOf(
        MenuModel(1L, "Iced Coffee Choco Hazelnut", "Coffee", 24000, 25),
        MenuModel(2L, "Signature Dark Chocolate", "Non-Coffee", 25000, 20),
        MenuModel(3L, "Caramel Latte Jambang", "Coffee", 27000, 18),
        MenuModel(4L, "Matcha Choco Fusion", "Non-Coffee", 26000, 15)
    )
}