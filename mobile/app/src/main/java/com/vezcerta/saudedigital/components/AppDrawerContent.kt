package com.vezcerta.saudedigital.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vezcerta.saudedigital.ui.theme.ThemeError
import com.vezcerta.saudedigital.ui.theme.ThemeSurface
import com.vezcerta.saudedigital.ui.theme.ThemeTextPrimary
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

/**
 * Conteúdo do menu lateral (drawer) do aplicativo.
 */
@Composable
fun AppDrawerContent(
    onClose: () -> Unit,
    onSobreClick: () -> Unit,
    onConfiguracoesClick: () -> Unit,
    onSairClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalDrawerSheet(
        modifier = modifier.width(260.dp),
        drawerContainerColor = ThemeSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Fechar menu",
                        tint = ThemeTextPrimary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            DrawerMenuItem(
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                label = "Sobre o aplicativo",
                contentColor = ThemeTextPrimary,
                onClick = onSobreClick,
            )

            DrawerMenuItem(
                icon = Icons.Outlined.Settings,
                label = "Configurações",
                contentColor = ThemeTextPrimary,
                onClick = onConfiguracoesClick,
            )

            DrawerMenuItem(
                icon = Icons.AutoMirrored.Outlined.Logout,
                label = "Sair",
                contentColor = ThemeError,
                onClick = onSairClick,
            )
        }
    }
}

@Composable
private fun DrawerMenuItem(
    icon: ImageVector,
    label: String,
    contentColor: Color,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        },
        selected = false,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
        },
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = contentColor,
            unselectedTextColor = contentColor,
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun AppDrawerContentPreview() {
    VezCertaTheme {
        AppDrawerContent(
            onClose = {},
            onSobreClick = {},
            onConfiguracoesClick = {},
            onSairClick = {},
        )
    }
}
