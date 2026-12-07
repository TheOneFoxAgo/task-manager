package com.trkpo.taskmanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.trkpo.taskmanager.R
import com.trkpo.taskmanager.ui.theme.TaskManagerTheme

@Composable
fun TaskCard(
    name: String,
    description: String?,
    isActive: Boolean,
    delete: @Composable () -> Unit,
    actions: @Composable () -> Unit,
) {
    val textColor = if (isActive) {
        Color.Unspecified
    } else {
        MaterialTheme.colorScheme.outline
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surfaceDim
        }
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleLarge,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                delete()
            }
            if (description != null) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor,
                )
            }
            actions()
        }
    }
}

@Preview
@Composable
fun PreviewTaskCard() {
    TaskManagerTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TaskCard(
                name = "Name",
                description = "Description",
                isActive = true,
                delete = {},
                actions = {},
            )
            TaskCard(
                name = "Name",
                description = "Description",
                isActive = false,
                delete = {},
                actions = {},
            )
            TaskCard(
                name = "Name",
                description = null,
                isActive = true,
                delete = {},
                actions = {},
            )
            TaskCard(
                name = "Name",
                description = "Description",
                isActive = true,
                delete = {
                    TaskCardDefaults.DeleteButton(onClick = {})
                },
                actions = {
                    Row {
                        TaskCardDefaults.RejectButton { }
                        Spacer(Modifier.weight(1f))
                        TaskCardDefaults.DoneButton { }
                    }
                },
            )
        }
    }
}

object TaskCardDefaults {
    @Composable
    fun DeleteButton(
        onClick: () -> Unit,
    ) {
        IconButton(
            onClick = onClick,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        ) {
            Icon(
                painterResource(R.drawable.ic_delete),
                contentDescription = null,
            )
        }
    }

    @Composable
    fun RejectButton(
        onClick: () -> Unit,
    ) = ButtonWithIcon(
        icon = painterResource(R.drawable.ic_cross),
        text = stringResource(R.string.reject),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        ),
        onClick = onClick,
    )


    @Composable
    fun TakeButton(
        onClick: () -> Unit,
    ) = ButtonWithIcon(
        icon = painterResource(R.drawable.ic_archive),
        text = stringResource(R.string.take_task),
        colors = ButtonDefaults.buttonColors(),
        onClick = onClick,
    )

    @Composable
    fun DoneButton(
        onClick: () -> Unit,
    ) = ButtonWithIcon(
        icon = painterResource(R.drawable.ic_check),
        text = stringResource(R.string.done),
        colors = ButtonDefaults.buttonColors(),
        onClick = onClick,
    )

    @Composable
    private fun ButtonWithIcon(
        icon: Painter,
        text: String,
        colors: ButtonColors,
        onClick: () -> Unit,
    ) {
        Button(
            onClick = onClick,
            contentPadding =
                ButtonDefaults.contentPaddingFor(
                    ButtonDefaults.MinHeight,
                    hasStartIcon = true,
                ),
            colors = colors
        ) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(text)
        }
    }
}
