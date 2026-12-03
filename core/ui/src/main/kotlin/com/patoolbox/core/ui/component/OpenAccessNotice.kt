package com.patoolbox.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.patoolbox.core.designsystem.component.PaCard
import com.patoolbox.core.designsystem.component.PaIllustration
import com.patoolbox.core.designsystem.component.PaScene
import com.patoolbox.core.designsystem.theme.LocalPaDimens
import com.patoolbox.core.ui.R

/**
 * 「札は目印であってロックではない」ことを示す案内帯。
 *
 * ツールカードには「中級」「上級」の札が付くが、操作制限は設けていない。
 * 開いた錠前のイラストを左に配置し、すべてのツールを開けることを視覚的に伝える。
 */
@Composable
fun OpenAccessNotice(
    modifier: Modifier = Modifier,
) {
    val dimens = LocalPaDimens.current

    PaCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = dimens.spaceMd,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimens.spaceMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PaIllustration(
                scene = PaScene.OPEN_ACCESS,
                contentDescription = stringResource(R.string.open_access_image),
                modifier = Modifier.size(width = 64.dp, height = 44.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(dimens.spaceXs),
            ) {
                Text(
                    text = stringResource(R.string.open_access_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.open_access_body_level),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
