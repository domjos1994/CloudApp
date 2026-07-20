/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.custom

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults.ScreenOffset
import androidx.compose.material3.FloatingToolbarDefaults.floatingToolbarVerticalNestedScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.ThreePaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.LoremIpsum
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random
import kotlin.text.lowercase
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun <T> CAListView(
    items: List<CAListItem>,
    onLoadList: () -> Unit,
    onLoadDetails: (CAListItem) -> T,
    colorForeground: Color,
    colorBackground: Color,
    modifier: Modifier = Modifier,
    detailsPane: @Composable ((T) -> Unit)? = null,
    order: CAOrder = CAOrder.NONE,
    contextMenu: List<CAActionItem> = listOf(),
    toolbarMenu: List<CAToolbarItem> = listOf(),
    filters: Map<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit> = mapOf(),
    initialFilter: String = "",
    config: CAListViewConfig = CAListViewConfig(),
    loading: Boolean = false
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(initialFilter) }
    var orderState by remember { mutableStateOf(order) }
    var page by remember { mutableIntStateOf(1) }
    val perPage = 10
    val loadedItems = remember { mutableStateOf<List<CAListItem>>(emptyList()) }
    val maxSize = remember { mutableIntStateOf(1) }
    val navigator = rememberListDetailPaneScaffoldNavigator<Any>()
    val selectedItem = remember { mutableStateOf<CAListItem?>(null) }
    val co = rememberCoroutineScope()

    BackHandler(navigator.canNavigateBack()) {
        co.launch { navigator.navigateBack() }
    }

    LaunchedEffect(items) {
        onLoadList()
    }

    LaunchedEffect(orderState, page, search, filter, items) {
        if (search.isNotEmpty()) delay(300)

        var filtered = if (search.isNotEmpty()) {
            val query = search.lowercase().trim()
            items.filter { it.title.lowercase().contains(query) ||
            it.description.lowercase().contains(query) ||
            it.searchableItems.any { s -> s.lowercase().contains(query) } }
        } else items

        filtered = when(orderState) {
            CAOrder.TITLE_ASC -> filtered.sortedBy { it.title }
            CAOrder.TITLE_DESC -> filtered.sortedByDescending { it.title }
            CAOrder.DESCRIPTION_ASC -> filtered.sortedBy { it.description }
            CAOrder.DESCRIPTION_DESC -> filtered.sortedByDescending { it.description }
            else -> filtered
        }

        val maxPossiblePage = if (filtered.isEmpty()) 1 else (filtered.size + perPage - 1) / perPage
        if (page > maxPossiblePage) page = maxPossiblePage

        val startIndex = (page - 1) * perPage
        val endIndex = minOf(startIndex + perPage, filtered.size)

        loadedItems.value = if (startIndex in filtered.indices) {
            filtered.subList(startIndex, endIndex).toList()
        } else emptyList()

        maxSize.intValue = filtered.count { !it.excludedFromPagination }
    }

    ListDetailPaneScaffold(
        directive = navigator.scaffoldDirective,
        value = navigator.scaffoldValue,
        listPane = {
            AnimatedPane {
                ListView(
                    loading = loading,
                    toolbarMenu = toolbarMenu,
                    elements = loadedItems.value,
                    contextMenu = contextMenu,
                    maxItems = maxSize.intValue,
                    page = page,
                    perPage = perPage,
                    order = orderState,
                    search = search,
                    filter = filter,
                    filters = filters,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground,
                    selectItem = { item ->
                        selectedItem.value = item
                        handleAction(
                            item = item,
                            showDetails = item.config?.detailsOnClick ?: config.detailsOnClick,
                            doDefault = item.config?.defaultActionOnClick ?: config.defaultActionOnClick,
                            hasDetails = detailsPane != null,
                            navigator = navigator,
                            scope = co,
                            contextMenu = contextMenu
                        )
                    },
                    onLongClick = { item ->
                        selectedItem.value = item
                        handleAction(
                            item = item,
                            showDetails = item.config?.detailsOnLongClick ?: config.detailsOnLongClick,
                            doDefault = item.config?.defaultActionOnLongClick ?: config.defaultActionOnLongClick,
                            hasDetails = detailsPane != null,
                            navigator = navigator,
                            scope = co,
                            contextMenu = contextMenu
                        )
                    },
                    updateState = { p, o -> page = p; orderState = o },
                    updateFilter = { s, f -> search = s; filter = f; page = 1 },
                    customFilter = config.customFilter
                )
            }
        },
        detailPane = {
            if (detailsPane != null) {
                AnimatedPane {
                    Column {
                        Row {
                            Column(
                                modifier = Modifier.height(40.dp),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.Center
                            ) {
                                IconButton(
                                    onClick = { co.launch { navigator.navigateBack() } },
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Default.ArrowBack,
                                        contentDescription = "Back",
                                        tint = colorForeground
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = colorForeground)
                        Row {
                            if(selectedItem.value != null) {
                                detailsPane(onLoadDetails(selectedItem.value!!))
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier.background(colorBackground)
    )
}


@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun handleAction(
    item: CAListItem,
    showDetails: Boolean,
    doDefault: Boolean,
    hasDetails: Boolean,
    navigator: ThreePaneScaffoldNavigator<Any>,
    scope: CoroutineScope,
    contextMenu: List<CAActionItem>
) {
    if (showDetails && hasDetails) {
        scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail) }
    } else if (doDefault) {
        (item.actions.find { it.default } ?: contextMenu.find { it.default })?.action?.invoke(item)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ListView(
    elements: List<CAListItem>,
    toolbarMenu: List<CAToolbarItem>,
    contextMenu: List<CAActionItem>,
    loading: Boolean,
    selectItem: (CAListItem) -> Unit,
    updateState: (Int, CAOrder) -> Unit,
    updateFilter: (String, String) -> Unit,
    page: Int,
    perPage: Int,
    order: CAOrder,
    maxItems: Int,
    search: String,
    filter: String,
    filters: Map<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>,
    customFilter: Boolean,
    colorForeground: Color,
    colorBackground: Color,
    onLongClick: (CAListItem) -> Unit
) {
    val maxPage = if (maxItems <= 0) 1 else (maxItems + perPage - 1) / perPage
    val expanded = remember { mutableStateOf(false) }

    ConstraintLayout(modifier = Modifier.fillMaxSize()) {
        val (list, footer) = createRefs()

        Box(
            modifier = Modifier.constrainAs(list) {
                top.linkTo(parent.top); bottom.linkTo(footer.top)
                start.linkTo(parent.start); end.linkTo(parent.end)
                width = Dimension.fillToConstraints
                height = Dimension.fillToConstraints
            }
        ) {
            var expanded by remember { mutableStateOf(true) }
            if(toolbarMenu.isNotEmpty()) {
                Toolbar(
                    expanded = expanded,
                    item = null,
                    actions = toolbarMenu,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground,
                    modifier = Modifier.align(Alignment.BottomCenter).offset(y = -ScreenOffset).zIndex(1f)
                )
            }

            LazyColumn(
                modifier = Modifier.floatingToolbarVerticalNestedScroll(
                    expanded = expanded,
                    onExpand = { expanded = true },
                    onCollapse = { expanded = false },
                )
            ) {
                if (loading) {
                    items(10) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(50.dp).padding(2.dp)
                                .background(rememberCAShimmerBrush(), RoundedCornerShape(5.dp))
                        )
                    }
                } else {
                    items(items = elements) { item ->
                        ListItem(
                            item,
                            contextMenu,
                            selectItem,
                            onLongClick,
                            colorForeground,
                            colorBackground
                        )
                    }
                }
            }
        }

        // Footer-Bereich nutzt nun direkt die Props (page, order, search)
        Row(
            modifier = Modifier
                .constrainAs(footer) { bottom.linkTo(parent.bottom) }
                .padding(4.dp)
                .border(1.dp, colorForeground)
                .background(colorBackground)
                .height(if (expanded.value) 180.dp else 60.dp)
        ) {
            Column(modifier = Modifier.padding(4.dp)) {
                FilterBar(expanded.value, search, filter, filters, updateFilter, colorForeground, customFilter)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Back Button
                    IconButton(onClick = { updateState(page - 1, order) }, enabled = page > 1) {
                        Icon(Icons.AutoMirrored.Default.ArrowBack, "Back", tint = colorForeground)
                    }

                    // Sort Logic
                    Box(modifier = Modifier.weight(1f).clickable {
                        val nextOrder = nextOrder(order)
                        updateState(1, nextOrder)
                    }, contentAlignment = Alignment.Center) {
                        when(order) {
                            CAOrder.TITLE_ASC -> {
                                Row {
                                    Icon(painterResource(R.drawable.baseline_sort_by_alpha_24), "Sort", tint = colorForeground)
                                    Icon(painterResource(R.drawable.baseline_arrow_drop_down_24), "Sort", tint = colorForeground)
                                }
                            }
                            CAOrder.TITLE_DESC -> {
                                Row {
                                    Icon(painterResource(R.drawable.baseline_sort_by_alpha_24), "Sort", tint = colorForeground)
                                    Icon(painterResource(R.drawable.baseline_arrow_drop_up_24), "Sort", tint = colorForeground)
                                }
                            }
                            CAOrder.DESCRIPTION_ASC -> {
                                Row {
                                    Icon(painterResource(R.drawable.baseline_subject_24), "Sort", tint = colorForeground)
                                    Icon(painterResource(R.drawable.baseline_arrow_drop_down_24), "Sort", tint = colorForeground)
                                }
                            }
                            CAOrder.DESCRIPTION_DESC -> {
                                Row {
                                    Icon(painterResource(R.drawable.baseline_subject_24), "Sort", tint = colorForeground)
                                    Icon(painterResource(R.drawable.baseline_arrow_drop_up_24), "Sort", tint = colorForeground)
                                }
                            }
                            else -> Icon(painterResource(R.drawable.baseline_sort_by_alpha_24), "Sort", tint = colorForeground)
                        }
                    }

                    // Page Info
                    Text("$page / $maxPage ($maxItems)", color = colorForeground, modifier = Modifier.weight(1f))

                    // Expand Filter
                    IconButton(onClick = { expanded.value = !expanded.value }) {
                        Icon(
                            if (search.isEmpty() && filter.isEmpty())
                                painterResource(R.drawable.baseline_filter_alt_off_24)
                            else
                                painterResource(R.drawable.baseline_filter_alt_24),
                            "Filter",
                            tint = colorForeground
                        )
                    }

                    // Next Button
                    IconButton(onClick = { updateState(page + 1, order) }, enabled = page < maxPage) {
                        Icon(Icons.AutoMirrored.Default.ArrowForward, "Forward", tint = colorForeground)
                    }
                }
            }
        }
    }
}

private fun nextOrder(current: CAOrder) = when(current) {
    CAOrder.NONE -> CAOrder.TITLE_ASC
    CAOrder.TITLE_ASC -> CAOrder.TITLE_DESC
    CAOrder.TITLE_DESC -> CAOrder.DESCRIPTION_ASC
    CAOrder.DESCRIPTION_ASC -> CAOrder.DESCRIPTION_DESC
    else -> CAOrder.NONE
}

@Composable
private fun ListItem(
    element: CAListItem,
    contextMenu: List<CAActionItem>,
    selectItem: (CAListItem) -> Unit,
    onLongClick: (CAListItem) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {

    val heightIf: (Dp, Dp) -> Dp = { size1, size2 ->
        if(element.description.isEmpty() && element.customDescription == null) size1 else size2
    }

    Row(modifier = Modifier
        .background(colorBackground)
        .fillMaxWidth()
        .height(heightIf(30.dp, 50.dp))) {

        Column(
            modifier = Modifier
                .combinedClickable(
                    onClick = {selectItem(element)},
                    onLongClick = {onLongClick(element)}
                )
                .padding(1.dp)
                .weight(1f)
                .height(heightIf(28.dp, 48.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Icon(element, colorForeground)
        }
        Column(modifier = Modifier
            .combinedClickable(
                onClick = {selectItem(element)},
                onLongClick = {onLongClick(element)}
            )
            .padding(1.dp)
            .weight(9f)) {
            Row(modifier = Modifier
                .height(26.dp)
                .fillMaxWidth()) {
                Text(
                    text = element.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorForeground,
                    modifier = Modifier.basicMarquee()
                )
            }
            if(element.customDescription != null || element.description.isNotEmpty()) {
                Row(modifier = Modifier.height(22.dp).fillMaxWidth()) {
                    if(element.customDescription != null) {
                        element.customDescription!!(element.description)
                    } else {
                        Text(
                            text = element.description,
                            fontSize = 16.sp,
                            fontWeight = if(element.descriptionBold) FontWeight.Bold else FontWeight.Normal,
                            color = colorForeground,
                            modifier = Modifier.basicMarquee()
                        )
                    }
                }
            }
        }

        element.icons.forEach { icon ->
            Column(
                modifier = Modifier.padding(1.dp).weight(1f).height(heightIf(28.dp, 48.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                icon()
            }
        }

        if(contextMenu.any { !it.default } || element.actions.any { !it.default }) {
            Column(
                modifier = Modifier.padding(1.dp).weight(1f).height(heightIf(28.dp, 48.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {

                val showMenu = remember { mutableStateOf(false) }

                DropdownMenu(
                    expanded = showMenu.value,
                    onDismissRequest = { showMenu.value = false }
                ) {
                    contextMenu.filter { !it.default && it.visible(element) }.forEach { action ->
                        DropdownMenuItem(
                            text = { Text(action.name) },
                            onClick = {
                                action.action(element)
                                showMenu.value = false
                            },
                            leadingIcon = {
                                if(action.icon != null) {
                                    Icon(action.icon, contentDescription = action.name)
                                }
                                if(action.painter != null) {
                                    Icon(action.painter, contentDescription = action.name)
                                }
                            }
                        )

                    }
                    element.actions.filter { !it.default && it.visible(element) }.forEach { action ->
                        DropdownMenuItem(
                            text = { Text(action.name) },
                            onClick = {
                                action.action(element)
                                showMenu.value = false
                            },
                            leadingIcon = {
                                if(action.icon != null) {
                                    Icon(action.icon, contentDescription = action.name)
                                }
                                if(action.painter != null) {
                                    Icon(action.painter, contentDescription = action.name)
                                }
                            }
                        )

                    }
                }

                IconButton(
                    onClick = {
                        showMenu.value = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Dropdown-Menu",
                        tint = colorForeground
                    )
                }
            }
        }
    }
    HorizontalDivider(thickness = 1.dp, color = colorForeground)
}

@Composable
fun CAFilterElement(
    selectedFilter: String,
    count: Int,
    title: String,
    colorForeground: Color,
    isFiltered: (Boolean) -> Unit,
    updateFilter: (String) -> Unit,
    extraContent: @Composable (RowScope.() -> Unit)? = null) {

    BadgedBox(
        badge = {Badge { Text("$count") }},
        modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp)
            .clickable {
                if(selectedFilter == title) {
                    updateFilter("")
                    isFiltered(true)
                } else {
                    updateFilter(title)
                    isFiltered(false)
                }
            }
    ) {
        Row {
            Column(modifier = Modifier.weight(9f)) {
                Text(
                    text = title,
                    color = colorForeground,
                    fontWeight = if(selectedFilter == title) FontWeight.Bold else FontWeight.Normal,
                )
            }
            if(extraContent != null) {
                extraContent()
            }
        }
    }
}

@Composable
private fun Icon(element: CAListItem, colorForeground: Color) {
    if(element.icon != null) {
        Icon(
            imageVector = element.icon,
            contentDescription = element.title,
            tint = colorForeground
        )
    } else if(element.painter != null) {
        Icon(
            painter = element.painter,
            contentDescription = element.title,
            tint = colorForeground
        )
    } else if(element.image != null) {
        Icon(
            bitmap = element.image,
            contentDescription = element.title,
            tint = colorForeground
        )
    } else if(element.composeIcon != null) {
        element.composeIcon!!()
    }
}

data class CAListItem(
    var id: String, val title: String, val description: String,
    val icon: ImageVector? = null,
    @Transient
    var composeIcon: (@Composable () -> Unit)? = null,
    val painter: Painter? = null,
    val image: ImageBitmap? = null,
    var selected: Boolean = false,
    val deletable: Boolean = true,
    val icons: List<@Composable () -> Unit> = listOf()) {
    val uid: String = UUID.randomUUID().toString()
    var actions: MutableList<CAActionItem> = mutableListOf()
    val key: String = UUID.randomUUID().toString()
    var descriptionBold: Boolean = false
    val searchableItems: MutableList<String> = mutableListOf()
    var excludedFromPagination: Boolean = false
    @Transient
    var customDescription: (@Composable (String) -> Unit)? = null

    var config: CAListViewConfig? = null
}

data class CAActionItem(val name: String, val icon: ImageVector? = null, val painter: Painter? = null, val action: (CAListItem) -> Boolean, val color: Color = Color.Transparent, val default: Boolean = false, val visible: (CAListItem) -> Boolean = {true})

data class CAToolbarItem(val name: String, val icon: ImageVector? = null, val painter: Painter? = null, val action: (CAListItem?) -> Boolean, var trailing: Boolean = true, val default: Boolean = false, val enabled: Boolean = true)

enum class CAOrder {
    NONE,
    TITLE_ASC,
    TITLE_DESC,
    DESCRIPTION_ASC,
    DESCRIPTION_DESC
}

@Composable
fun rememberCAShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition()
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    return Brush.linearGradient(
        colors = listOf(
            Color.LightGray.copy(alpha = 0.6f),
            Color.LightGray.copy(alpha = 0.2f),
            Color.LightGray.copy(alpha = 0.6f),
        ),
        start = Offset.Zero,
        end = Offset(x = translateAnim, y = translateAnim)
    )
}

data class CAListViewConfig(
    val detailsOnClick: Boolean = true,
    val detailsOnLongClick: Boolean = false,
    val defaultActionOnClick: Boolean = false,
    val defaultActionOnLongClick: Boolean = true,
    val customFilter: Boolean = false
)

@Composable
private fun FilterBar(
    expanded: Boolean,
    search: String,
    filter: String,
    filters: Map<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>,
    updateFilter: (String, String) -> Unit,
    colorForeground: Color,
    isCustom: Boolean = false) {

    val currentFilter = remember { mutableStateOf(filter) }
    val currentSearch = remember { mutableStateOf(search) }

    if(expanded) {
        if(filters.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .height(80.dp)
                    .verticalScroll(rememberScrollState())) {
                Column {
                    filters.forEach { f ->
                        Row(
                            modifier = Modifier
                                .clickable {
                                    if(currentFilter.value == f.key) {
                                        currentFilter.value = ""
                                    } else {
                                        currentFilter.value = f.key
                                    }
                                    updateFilter(currentSearch.value, currentFilter.value)
                                }
                                .fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.weight(if(isCustom) 10f else 1f)) {
                                    f.value({ state ->
                                        if(!state) {
                                            updateFilter(currentSearch.value, "filtered")
                                        } else {
                                            updateFilter(currentSearch.value, currentFilter.value)
                                        }
                                    }) { text ->
                                        updateFilter(currentSearch.value, text)
                                    }
                                }
                                if(!isCustom) {
                                    Column(modifier = Modifier.weight(9f)) {
                                        Text(f.key, color = colorForeground, fontWeight = if(f.key == currentFilter.value) FontWeight.Bold else FontWeight.Normal)
                                    }
                                }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.height(60.dp)) {
            OutlinedTextField(
                value = currentSearch.value,
                onValueChange = {
                    currentSearch.value = it
                    updateFilter(currentSearch.value, currentFilter.value)
                },
                label = {
                    Text(stringResource(R.string.sys_search), color = colorForeground)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Toolbar(expanded: Boolean, item: CAListItem?, actions: List<CAToolbarItem>, colorForeground: Color, colorBackground: Color, modifier: Modifier = Modifier) {
    val items = actions.filter { it.default }
    val isExpanded = remember { mutableStateOf(if(items.isEmpty()) false else expanded) }
    HorizontalFloatingToolbar(
        modifier = modifier,
        colors = FloatingToolbarColors(
            toolbarContainerColor = colorForeground,
            toolbarContentColor = colorBackground,
            fabContainerColor = colorBackground,
            fabContentColor = colorForeground
        ),
        expanded = isExpanded.value,
        leadingContent = {
            actions.filter { it.trailing && !it.default }.forEach { action ->
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text(action.name) } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {action.action(item)}, enabled = action.enabled) {
                        if(action.icon != null) {
                            Icon(imageVector = action.icon, contentDescription = action.name)
                        } else if(action.painter != null) {
                            Icon(painter = action.painter, contentDescription = action.name)
                        }
                    }
                }
            }
        },
        trailingContent = {
            actions.filter { !it.trailing && !it.default }.forEach { action ->
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text(action.name) } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {action.action(item)}, enabled = action.enabled) {
                        if(action.icon != null) {
                            Icon(imageVector = action.icon, contentDescription = action.name)
                        } else if(action.painter != null) {
                            Icon(painter = action.painter, contentDescription = action.name)
                        }
                    }
                }
            }
        }
    ) {
        if(items.isNotEmpty()) {
            items.forEach { action ->
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text(action.name) } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {action.action(item)}, enabled = action.enabled) {
                        if(action.icon != null) {
                            Icon(imageVector = action.icon, contentDescription = action.name)
                        } else if(action.painter != null) {
                            Icon(painter = action.painter, contentDescription = action.name)
                        }
                    }
                }
            }
        } else {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Expand") } },
                state = rememberTooltipState()
            ) {
                IconButton(onClick = {isExpanded.value = !isExpanded.value}) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Preview
@Composable
private fun ToolbarPreview() {
    val actions = listOf(
        CAToolbarItem("Test 1", action = {true}, icon = Icons.Default.Add, default = true),
        CAToolbarItem("Test 2", action = {true}, icon = Icons.Default.Edit),
        CAToolbarItem("Test 3", action = {true}, icon = Icons.Default.Delete, trailing = false)
    )

    CloudAppTheme {
        var expanded by remember { mutableStateOf(true) }

        Box(modifier = Modifier.fillMaxSize().background(Color.Blue)) {
            Toolbar(
                expanded = expanded,
                item = null,
                actions = actions,
                colorForeground = Color.White,
                colorBackground = Color.Blue,
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = -ScreenOffset).zIndex(1f)
            )

            LazyColumn(
                modifier =
                    Modifier.floatingToolbarVerticalNestedScroll(
                        expanded = expanded,
                        onExpand = { expanded = true },
                        onCollapse = { expanded = false },
                    ),
                state = rememberLazyListState(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(50) {
                    Text("Item $it", color = Color.White)
                }
            }
        }
    }
}

@Preview
@Composable
private fun CAFilterBar() {
    val app = remember { mutableStateOf(false) }
    val server = remember { mutableStateOf(false) }
    CloudAppTheme {
        Column(modifier = Modifier.height(160.dp)) {
            FilterBar(
                true,
                "",
                "",
                filters = mapOf(
                    "app" to {_,_->
                        BadgedBox(
                            badge = {Badge { Text("8") }},
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row {
                                Column(modifier = Modifier.weight(9f)) {
                                    Text(stringResource(R.string.notification_app))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Checkbox(
                                        app.value,
                                        onCheckedChange = {
                                            app.value = it
                                        }
                                    )
                                }
                            }
                        }
                    },
                    "server" to {_,_->
                        BadgedBox(
                            badge = {Badge { Text("12") }},
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row {
                                Column(modifier = Modifier.weight(9f)) {
                                    Text(stringResource(R.string.notification_server))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Checkbox(
                                        server.value,
                                        onCheckedChange = {
                                            server.value = it
                                        }
                                    )
                                }
                            }
                        }
                    }
                ),
                { _, _ -> },
                Color.Black,
                true
            )
        }
    }
}

@Preview
@Composable
private fun CAListViewSimple(
    @PreviewParameter(LoremIpsum::class)
    text: String
) {
    val actions = listOf(
        CAToolbarItem("Test 1", action = {true}, icon = Icons.Default.Add, default = true),
        CAToolbarItem("Test 2", action = {true}, icon = Icons.Default.Edit),
        CAToolbarItem("Test 3", action = {true}, icon = Icons.Default.Delete, trailing = false)
    )
    val items = mutableListOf<CAListItem>()
    val data = text.split(" ")
    val max = data.size - 1
    val random = Random(max)
    for(i in 1.. 200) {
        val title = random.nextInt(max)
        val description = random.nextInt(max)

        items.add(CAListItem("$i", data[title], data[description]))
    }
    val onLoadList: () -> Unit = {}

    val onLoadDetails: (CAListItem) -> Item = { ca -> Item(ca.id, ca.title, ca.description) }

    CloudAppTheme {
        CAListView(
            items = items,
            onLoadList = onLoadList,
            onLoadDetails = onLoadDetails,
            detailsPane = { item ->
                Column(Modifier.padding(16.dp)) {
                    Text(text = "Detail-View")
                    Text(item.title, fontWeight = FontWeight.Bold)
                    Text(item.description)
                }
            },
            toolbarMenu = actions,
            colorForeground = Color.Black,
            colorBackground = Color.White
        )
    }
}

private data class Item(val id: String, val title: String, val description: String)