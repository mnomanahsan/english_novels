package com.novels.book.stories.View_mode

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novels.book.stories.models.CategoriesModel
import com.novels.book.stories.repository.NovelsNetworkRepository
import com.novels.book.stories.response_class.Response
import com.novels.book.stories.utils.FirebaseUtils
import kotlinx.coroutines.launch

class CategoriesViewModel(private val repo: NovelsNetworkRepository) : ViewModel() {

//    val apikey = FirebaseUtils.Api_key.toString()
    private val _categoryData= MutableLiveData<Response<List<CategoriesModel>>>()
    val catagoriesLD get()  =_categoryData

    fun loadCategories() {

        val apikey = FirebaseUtils.Api_key

        if (apikey.isNullOrBlank()) {
            _categoryData.value = Response.Error(
                IllegalStateException(
                    "Configuration load nahi hui. Dobara try karein."
                )
            )
            return
        }
        _categoryData.value= Response.Loading()

        viewModelScope.launch {
            try {
                val data=repo.loadCategories(apikey)
                _categoryData.value= Response.Success(data)
            }catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _categoryData.value= Response.Error(e)
            }
        }
    }
}