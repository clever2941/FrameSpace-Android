package com.example.framespace // 请替换为你实际的包名

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            // 应用项目的基础主题 (如果没有自定义 Theme，直接使用 MaterialTheme)
            MaterialTheme {
                // Surface 用于设置基础背景色，契合 Material 3 规范
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // 核心路由状态：默认停留在 "login" 页面
                    var currentScreen by remember { mutableStateOf("login") }

                    // 使用 Crossfade 添加页面切换时的淡入淡出动画
                    Crossfade(
                        targetState = currentScreen,
                        label = "Screen_Transition_Animation"
                    ) { screen ->
                        // 根据当前状态，渲染对应的页面组合函数
                        when (screen) {
                            "login" -> {
                                LoginScreen(
                                    onLoginSuccess = {
                                        // 接收到登录成功的回调，修改状态，触发 UI 重组
                                        currentScreen = "movieList"
                                    }
                                )
                            }
                            "movieList" -> {
                                MovieListScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}