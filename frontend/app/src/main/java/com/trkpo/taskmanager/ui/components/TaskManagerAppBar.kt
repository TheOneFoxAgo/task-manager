package com.trkpo.taskmanager.ui.components

import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.trkpo.taskmanager.R

@Composable
fun TaskManagerAppBar(
    title: String,
    onBack: (() -> Unit)? = null,
    onInfo: (() -> Unit)? = null,
) {
    CenterAlignedTopAppBar(
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        painterResource(R.drawable.ic_back),
                        contentDescription = stringResource(R.string.back_button)
                    )
                }
            }
        },
        title = {
            Text(
                title,
                textAlign = TextAlign.Center
            )
        },
        actions = {
            if (onInfo != null) {
                IconButton(onClick = onInfo) {
                    Icon(
                        painterResource(R.drawable.ic_info),
                        contentDescription = stringResource(R.string.info)
                    )
                }
            }
        }
    )
}
