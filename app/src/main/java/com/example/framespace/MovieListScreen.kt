package com.example.framespace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * 电影列表主页面
 * 使用 Scaffold 构建典型 Material 3 页面布局
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieListScreen() {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        // 1. 顶部导航栏
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "影格 FrameSpace - 热映与经典",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                // 设置顶部栏颜色（可选，此处使用 M3 默认的 Surface 颜色）
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        // innerPadding 包含了 TopAppBar 占据的高度，必须应用到内容区域

        // 2. 电影长列表
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding), // 应用来自 Scaffold 的内边距，防止内容被遮挡
            // 控制 Item 之间的纵向间距
            verticalArrangement = Arrangement.spacedBy(4.dp),
            // 为列表底部增加一些额外的 padding，防止最后一个项目紧贴边缘
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            // 3. 渲染数据列表
            items(
                items = MockData.movies,
                key = { it.id } // 强烈建议提供 Key，有利于 LazyColumn 的重组性能优化
            ) { movie ->
                MovieItem(
                    movie = movie,
                    modifier = Modifier.animateItem() // 如果是 Compose 1.7.0+, 此方法可增加简单的增删动画
                )
            }
        }
    }
}

@Preview(showSystemUi = true)
@Composable
fun MovieListScreenPreview() {
    // 包装在应用的主题内
    MaterialTheme {
        MovieListScreen()
    }
}