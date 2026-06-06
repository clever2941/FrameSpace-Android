package com.example.framespace

import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

suspend fun <T> fetchApi(block: suspend () -> ApiResult<T>): T {
    try {
        val response = block()
        if (!response.isSuccess) {
            throw ApiException(response.code, response.msg)
        }
        return response.data
            ?: throw ApiException(response.code, response.msg.ifBlank { "响应数据为空" })
    } catch (e: ApiException) {
        throw e
    } catch (e: HttpException) {
        throw NetworkException("服务器错误 (${e.code()})", e)
    } catch (e: SocketTimeoutException) {
        throw NetworkException("请求超时，请检查网络连接", e)
    } catch (e: UnknownHostException) {
        throw NetworkException("无法连接服务器，请检查地址与网络", e)
    } catch (e: IOException) {
        throw NetworkException("网络连接失败，请稍后重试", e)
    } catch (e: Exception) {
        if (e is NetworkException || e is ApiException) throw e
        throw NetworkException(e.message ?: "未知错误", e)
    }
}
