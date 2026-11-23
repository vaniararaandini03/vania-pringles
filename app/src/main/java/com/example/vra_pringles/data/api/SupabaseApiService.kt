package com.example.vra_pringles.data.api

import com.example.vra_pringles.data.model.BahanBakuModel
import com.example.vra_pringles.data.model.MenuModel
import com.example.vra_pringles.data.model.UserModel
import retrofit2.Response
import retrofit2.http.*

interface SupabaseApiService {

    // ================= 1. REGISTER (TABLE: users) =================
    @POST("users")
    suspend fun registerUser(@Body user: UserModel): Response<Unit>

    // ================= 2. CRUD TABLE: menus =================
    @POST("menus")
    suspend fun createMenu(@Body menu: MenuModel): Response<Unit>

    @GET("menus")
    suspend fun getMenus(
        @Query("order") order: String = "id.asc"
    ): List<MenuModel>

    @PATCH("menus")
    suspend fun updateMenu(
        @Query("id") idFilter: String,
        @Body menu: MenuModel
    ): Response<Unit>

    @DELETE("menus")
    suspend fun deleteMenu(
        @Query("id") idFilter: String
    ): Response<Unit>

    // ================= 3. CRUD TABLE: bahan_baku =================
    @POST("bahan_baku")
    suspend fun createBahanBaku(@Body bahan: BahanBakuModel): Response<Unit>

    @GET("bahan_baku")
    suspend fun getBahanBaku(
        @Query("order") order: String = "id.asc"
    ): List<BahanBakuModel>

    @PATCH("bahan_baku")
    suspend fun updateBahanBaku(
        @Query("id") idFilter: String,
        @Body bahan: BahanBakuModel
    ): Response<Unit>

    @DELETE("bahan_baku")
    suspend fun deleteBahanBaku(
        @Query("id") idFilter: String
    ): Response<Unit>
}