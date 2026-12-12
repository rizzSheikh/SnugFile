package com.droid.snugfile.feature.compress.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.droid.snugfile.R
import com.droid.snugfile.core.limit.SizeUnit

@Composable
internal fun unitLabel(unit: SizeUnit): String = stringResource(if (unit == SizeUnit.KB) R.string.unit_kb else R.string.unit_mb)
