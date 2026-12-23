package com.ptpws.ikikasir.screens.produk

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import com.ptpws.ikikasir.feature.promo.domain.model.Promo
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.ptpws.ikikasir.R
import com.ptpws.ikikasir.commond.interfamily
import com.ptpws.ikikasir.feature.produk.domain.model.Produk
import com.ptpws.ikikasir.feature.produk.presentation.viewmodel.DetailProdukUiProvider
import com.ptpws.ikikasir.feature.produk.presentation.viewmodel.HiltDetailProdukUiProvider
import com.ptpws.ikikasir.feature.produk.presentation.viewmodel.DetailProdukViewModel
import com.ptpws.ikikasir.screens.scanner.ArCoreModelViewerDialog
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailProdukScreen(
    onBack: () -> Unit = {},
    produkId: String? = null,
    onEditProduk: ((Produk) -> Unit)? = null,
    viewModel: DetailProdukUiProvider = HiltDetailProdukUiProvider(hiltViewModel<DetailProdukViewModel>())
) {
    var isBackProcessing by remember { mutableStateOf(false) }
    val handleBack = {
        if (!isBackProcessing) {
            isBackProcessing = true
            onBack()
        }
    }
    BackHandler(enabled = !isBackProcessing, onBack = handleBack)

    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var showArViewer by remember { mutableStateOf(false) }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    // TODO responsif: ambang 420.dp sengaja tidak diubah ke 340.dp karena akan mengubah
    // varian font/padding di HP 360dp & 411dp (harus tetap sama). Semua lebar 320-411dp
    // memakai varian "small" yang sama, hanya ruang lebarnya yang menyesuaikan.
    val isSmallScreen = screenWidth <= 420.dp
    val screenHorizontalPadding = if (isSmallScreen) 12.dp else 16.dp

    LaunchedEffect(produkId) {
        if (!produkId.isNullOrBlank()) {
            viewModel.loadProduk(produkId)
        }
    }

    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) {
            onBack()
        }
    }

    val currentProdukForAr = state.produk
    val canShowAr3D = state.isArEnabled && !currentProdukForAr?.arModelUrl.isNullOrBlank()
    if (showArViewer && canShowAr3D && currentProdukForAr != null) {
        ArCoreModelViewerDialog(
            show = showArViewer,
            productName = currentProdukForAr.name,
            productPrice = currentProdukForAr.sellingPrice,
            modelUrl = currentProdukForAr.arModelUrl,
            onDismissRequest = { showArViewer = false }
        )
    }

    if (state.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.requestDeleteDialog(false) },
            title = {
                Text(
                    text = "Hapus Produk",
                    fontFamily = interfamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin menghapus produk \"${state.produk?.name ?: ""}\"? Tindakan ini tidak dapat dibatalkan.",
                    fontFamily = interfamily
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteProduk() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Hapus", color = Color.White, fontFamily = interfamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { viewModel.requestDeleteDialog(false) }) {
                    Text("Batal", fontFamily = interfamily)
                }
            }
        )
    }

    Scaffold(
        containerColor = Color(0xFFF8FAFC),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detail Produk",
                        fontWeight = FontWeight.Bold,
                        fontFamily = interfamily,
                        fontSize = if (isSmallScreen) 16.sp else 18.sp,
                        color = Color(0xFF111827)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color(0xFF111827)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        bottomBar = {
            state.produk?.let { produk ->
                Surface(
                    color = Color.White,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = screenHorizontalPadding,
                                vertical = if (isSmallScreen) 10.dp else 12.dp
                            ),
                        horizontalArrangement = Arrangement.spacedBy(if (isSmallScreen) 8.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tombol Delete Icon (Merah Soft)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFEE2E2)),
                            modifier = Modifier
                                .size(if (isSmallScreen) 44.dp else 48.dp)
                                .clickable { viewModel.requestDeleteDialog(true) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Hapus Produk",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(if (isSmallScreen) 20.dp else 22.dp)
                                )
                            }
                        }

                        // Tombol Edit Produk (Biru Utama)
                        Button(
                            onClick = {
                                onEditProduk?.invoke(produk) ?: navigateToEditProduk(context, produk)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isSmallScreen) 44.dp else 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = if (isSmallScreen) 10.dp else 16.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(if (isSmallScreen) 16.dp else 18.dp)
                            )
                            Spacer(modifier = Modifier.width(if (isSmallScreen) 6.dp else 8.dp))
                            Text(
                                text = "Edit Produk",
                                fontFamily = interfamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = if (isSmallScreen) 14.sp else 15.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->

        if (state.isLoading && state.produk == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                com.ptpws.ikikasir.commond.DetailProdukShimmer()
            }
        } else {
            val produk = state.produk
            if (produk != null) {
                val activePromo = state.activePromo
                val discountAmount = if (activePromo != null) {
                    if (activePromo.discountType.equals("%", ignoreCase = true) || activePromo.discountType.contains("PERSEN", ignoreCase = true)) {
                        produk.sellingPrice * (activePromo.discountValue / 100.0)
                    } else {
                        activePromo.discountValue
                    }
                } else 0.0

                val effectiveSellingPrice = if (discountAmount > 0) {
                    (produk.sellingPrice - discountAmount).coerceAtLeast(0.0)
                } else {
                    produk.sellingPrice
                }

                val labaKotor = effectiveSellingPrice - produk.costPrice
                val marginPercent = if (effectiveSellingPrice > 0) (labaKotor / effectiveSellingPrice * 100) else 0.0

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(
                        start = screenHorizontalPadding,
                        top = 12.dp,
                        end = screenHorizontalPadding,
                        bottom = 84.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (isSmallScreen) 12.dp else 16.dp)
                ) {

                    // 1. Gambar Banner + Badges Overlay
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                // TODO responsif: tinggi banner tetap fixed (bukan aspectRatio)
                                // agar tampilan di HP 360dp tidak berubah.
                                .height(if (isSmallScreen) 175.dp else 210.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9))
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (produk.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = produk.imageUrl,
                                        contentDescription = produk.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Inventory2,
                                            contentDescription = null,
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(if (isSmallScreen) 52.dp else 64.dp)
                                        )
                                    }
                                }

                                // Overlay Badges
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(if (isSmallScreen) 10.dp else 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Kategori Badge Left
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color.White.copy(alpha = 0.95f)
                                    ) {
                                        Text(
                                            text = state.categoryName,
                                            fontSize = if (isSmallScreen) 11.sp else 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = interfamily,
                                            color = Color(0xFF1E293B),
                                            modifier = Modifier.padding(horizontal = if (isSmallScreen) 10.dp else 14.dp, vertical = 5.dp)
                                        )
                                    }

                                    // Stok Status Badge Right
                                    val isStokLow = produk.stock <= produk.lowStockThreshold
                                    val isStokEmpty = produk.stock <= 0
                                    val (badgeBg, badgeText, badgeLabel) = when {
                                        isStokEmpty -> Triple(Color(0xFFF1F5F9), Color(0xFF64748B), "STOK HABIS")
                                        isStokLow -> Triple(Color(0xFFFEE2E2), Color(0xFFEF4444), "STOK RENDAH")
                                        else -> Triple(Color(0xFFDCFCE7), Color(0xFF16A34A), "STOK AMAN")
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = badgeBg
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            fontSize = if (isSmallScreen) 10.sp else 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = interfamily,
                                            color = badgeText,
                                            modifier = Modifier.padding(horizontal = if (isSmallScreen) 9.dp else 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                // Tombol mengambang "AR 3D" hanya muncul jika Setting AR aktif & produk punya file .glb
                                if (state.isArEnabled && produk.arModelUrl.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color(0xFF05A66B),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(if (isSmallScreen) 10.dp else 14.dp)
                                            .clickable { showArViewer = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ViewInAr,
                                                contentDescription = "Lihat Mode AR 3D",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Lihat AR 3D",
                                                fontSize = if (isSmallScreen) 11.sp else 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = interfamily,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Info Utama Produk Card (Pills, Title, Line Divider, Harga Jual & Beli Cards presisi persis sama tinggi)
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                        ) {
                            Column(
                                modifier = Modifier.padding(if (isSmallScreen) 14.dp else 20.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isSmallScreen) 8.dp else 10.dp)
                            ) {
                                val hasBarcode = produk.barcode.isNotBlank()

                                // Pills Row: Barcode & Kategori
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (hasBarcode) Color(0xFFF1F5F9) else Color(0xFFFEF3C7),
                                        border = if (hasBarcode) null else BorderStroke(1.dp, Color(0xFFFDE68A)),
                                        modifier = if (!hasBarcode) {
                                            Modifier.clickable {
                                                onEditProduk?.invoke(produk) ?: navigateToEditProduk(context, produk)
                                            }
                                        } else Modifier
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (hasBarcode) Icons.Default.QrCode else Icons.Default.Info,
                                                contentDescription = null,
                                                tint = if (hasBarcode) Color(0xFF94A3B8) else Color(0xFFD97706),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (hasBarcode) produk.barcode else "Kode belum diisi",
                                                fontSize = 11.5.sp,
                                                fontFamily = interfamily,
                                                fontWeight = if (hasBarcode) FontWeight.Medium else FontWeight.SemiBold,
                                                color = if (hasBarcode) Color(0xFF475569) else Color(0xFFB45309),
                                                // Responsif: kode panjang dipotong (ellipsis) agar pil tidak menabrak pil kategori di HP 320dp
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFEEF2FF)
                                    ) {
                                        Text(
                                            text = state.categoryName.ifBlank { "Umum" },
                                            fontSize = 11.5.sp,
                                            fontFamily = interfamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF4F46E5),
                                            // Responsif: nama kategori panjang dipotong (ellipsis) agar pil tidak meluber di HP 320dp
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                // Nama Produk
                                Text(
                                    text = produk.name,
                                    fontSize = if (isSmallScreen) 18.sp else 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = interfamily,
                                    color = Color(0xFF0F172A)
                                )

                                // Divider Pemisah
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = Color(0xFFF1F5F9),
                                    thickness = 1.dp
                                )

                                // Pricing Cards Grid (Set IntrinsicSize.Max & fillMaxHeight agar persis SAMA TINGGI)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Left Card: HARGA JUAL
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "HARGA JUAL",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = interfamily,
                                                        color = Color(0xFF64748B),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                    if (discountAmount > 0 && activePromo != null) {
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = Color(0xFFFEF2F2)
                                                        ) {
                                                            Text(
                                                                text = if (activePromo.discountType.equals("%", ignoreCase = true) || activePromo.discountType.contains("PERSEN", ignoreCase = true)) {
                                                                    "-${if (activePromo.discountValue % 1.0 == 0.0) activePromo.discountValue.toInt() else activePromo.discountValue}%"
                                                                } else {
                                                                    "PROMO"
                                                                },
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = interfamily,
                                                                color = Color(0xFFDC2626),
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "Rp ${formatRupiah(effectiveSellingPrice)}",
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = interfamily,
                                                    color = Color(0xFF4F46E5),
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                                if (discountAmount > 0) {
                                                    Text(
                                                        text = "Rp ${formatRupiah(produk.sellingPrice)}",
                                                        fontSize = 10.sp,
                                                        fontFamily = interfamily,
                                                        color = Color(0xFF94A3B8),
                                                        textDecoration = TextDecoration.LineThrough,
                                                        maxLines = 1,
                                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (marginPercent >= 0) Color(0xFFECFDF5) else Color(0xFFFEF2F2)
                                            ) {
                                                Text(
                                                    text = "Margin ~${String.format(Locale.US, "%.1f%%", marginPercent)}",
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = interfamily,
                                                    color = if (marginPercent >= 0) Color(0xFF059669) else Color(0xFFDC2626),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Right Card: HARGA BELI (MODAL)
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = "HARGA BELI (MODAL)",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = interfamily,
                                                    color = Color(0xFF64748B),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Rp ${formatRupiah(produk.costPrice)}",
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = interfamily,
                                                    color = Color(0xFF1E293B),
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Manajemen Inventaris Card (Cards persis SAMA TINGGI)
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                        ) {
                            Column(
                                modifier = Modifier.padding(if (isSmallScreen) 14.dp else 18.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isSmallScreen) 10.dp else 14.dp)
                            ) {
                                // Header Row dengan Icon 3D Cube
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        // Responsif: judul boleh menyusut (ellipsis) agar tidak menabrak "Sesuaikan" di HP 320dp
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_cube_3d),
                                            contentDescription = null,
                                            tint = Color(0xFF4F46E5),
                                            modifier = Modifier.size(if (isSmallScreen) 18.dp else 22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(if (isSmallScreen) 8.dp else 10.dp))
                                        Text(
                                            text = "Manajemen Inventaris",
                                            fontSize = if (isSmallScreen) 14.sp else 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = interfamily,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }

                                    Text(
                                        text = "Sesuaikan",
                                        fontSize = if (isSmallScreen) 12.sp else 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = interfamily,
                                        color = Color(0xFF4F46E5),
                                        modifier = Modifier.clickable {
                                            onEditProduk?.invoke(produk) ?: navigateToEditProduk(context, produk)
                                        }
                                    )
                                }

                                // Stock Cards Grid (Tersedia & Minimum) - PERSIS SAMA TINGGI
                                val isLowStock = produk.stock <= produk.lowStockThreshold
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(if (isSmallScreen) 8.dp else 12.dp)
                                ) {
                                    // Stok Tersedia
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isLowStock) Color(0xFFFEF2F2) else Color(0xFFF8FAFC)
                                        ),
                                        border = BorderStroke(1.dp, if (isLowStock) Color(0xFFFEE2E2) else Color(0xFFF1F5F9))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(if (isSmallScreen) 10.dp else 14.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Stok Tersedia",
                                                    fontSize = if (isSmallScreen) 11.sp else 12.sp,
                                                    fontFamily = interfamily,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isLowStock) Color(0xFFEF4444) else Color(0xFF64748B)
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "${produk.stock}",
                                                        fontSize = if (isSmallScreen) 18.sp else 22.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = interfamily,
                                                        color = if (isLowStock) Color(0xFFEF4444) else Color(0xFF0F172A)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Unit",
                                                        fontSize = if (isSmallScreen) 11.5.sp else 13.sp,
                                                        fontFamily = interfamily,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isLowStock) Color(0xFFEF4444) else Color(0xFF64748B)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            if (isLowStock) {
                                                Text(
                                                    text = "⚠️ Di bawah batas",
                                                    fontSize = if (isSmallScreen) 9.5.sp else 10.sp,
                                                    fontFamily = interfamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFEF4444),
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            } else {
                                                Text(
                                                    text = "Stok mencukupi",
                                                    fontSize = if (isSmallScreen) 9.5.sp else 10.sp,
                                                    fontFamily = interfamily,
                                                    color = Color(0xFF16A34A),
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    // Stok Minimum
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(if (isSmallScreen) 10.dp else 14.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Stok Minimum",
                                                    fontSize = if (isSmallScreen) 11.sp else 12.sp,
                                                    fontFamily = interfamily,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color(0xFF64748B)
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "${produk.lowStockThreshold}",
                                                        fontSize = if (isSmallScreen) 18.sp else 22.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = interfamily,
                                                        color = Color(0xFF0F172A)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Unit",
                                                        fontSize = if (isSmallScreen) 11.5.sp else 13.sp,
                                                        fontFamily = interfamily,
                                                        color = Color(0xFF64748B)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Notifikasi otomatis aktif",
                                                fontSize = if (isSmallScreen) 9.5.sp else 10.sp,
                                                fontFamily = interfamily,
                                                color = Color(0xFF94A3B8),
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Sub-Row: HPP & Estimasi Laba Kotor
                                val isProfitable = labaKotor >= 0

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(if (isSmallScreen) 10.dp else 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f, fill = false)) {
                                            Text(
                                                text = if (isSmallScreen) "Modal (HPP)" else "Harga Modal Pokok (HPP)",
                                                fontSize = if (isSmallScreen) 10.5.sp else 11.sp,
                                                fontFamily = interfamily,
                                                color = Color(0xFF64748B)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Rp ${formatRupiah(produk.costPrice)}",
                                                fontSize = if (isSmallScreen) 13.sp else 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = interfamily,
                                                color = Color(0xFF0F172A)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = if (isSmallScreen) "Estimasi Laba" else "Estimasi Laba Kotor",
                                                fontSize = if (isSmallScreen) 10.5.sp else 11.sp,
                                                fontFamily = interfamily,
                                                color = Color(0xFF64748B)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (isProfitable) "+Rp ${formatRupiah(labaKotor)} / unit" else "-Rp ${formatRupiah(kotlin.math.abs(labaKotor))} / unit",
                                                fontSize = if (isSmallScreen) 12.5.sp else 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = interfamily,
                                                color = if (isProfitable) Color(0xFF16A34A) else Color(0xFFEF4444)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Pengaturan Diskon Card
                    item {
                        val activePromos = state.activePromos
                        val hasDiscount = activePromos.isNotEmpty()

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                        ) {
                            Column(
                                modifier = Modifier.padding(if (isSmallScreen) 14.dp else 18.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isSmallScreen) 10.dp else 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        // Responsif: judul boleh menyusut (ellipsis) agar tidak menabrak badge diskon di HP 320dp
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocalOffer,
                                            contentDescription = null,
                                            tint = Color(0xFF4F46E5),
                                            modifier = Modifier.size(if (isSmallScreen) 18.dp else 20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(if (isSmallScreen) 8.dp else 10.dp))
                                        Text(
                                            text = "Diskon",
                                            fontSize = if (isSmallScreen) 14.sp else 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = interfamily,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }

                                    if (hasDiscount) {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = Color(0xFFECFDF5),
                                            border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                                        ) {
                                            Text(
                                                text = "Diskon Aktif",
                                                fontSize = if (isSmallScreen) 11.sp else 12.sp,
                                                fontFamily = interfamily,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF059669),
                                                modifier = Modifier.padding(horizontal = if (isSmallScreen) 8.dp else 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Tidak Ada Diskon",
                                            fontSize = if (isSmallScreen) 11.sp else 12.sp,
                                            fontFamily = interfamily,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                }

                                if (hasDiscount) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        activePromos.forEach { promo ->
                                            val promoDiscountNominal = if (promo.discountType.equals("%", ignoreCase = true) || promo.discountType.contains("PERSEN", ignoreCase = true)) {
                                                produk.sellingPrice * (promo.discountValue / 100.0)
                                            } else {
                                                promo.discountValue
                                            }
                                            val discountPillText = if (promo.discountType.equals("%", ignoreCase = true) || promo.discountType.contains("PERSEN", ignoreCase = true)) {
                                                "${if (promo.discountValue % 1.0 == 0.0) promo.discountValue.toInt() else promo.discountValue}%"
                                            } else {
                                                "Rp ${formatRupiah(promo.discountValue)}"
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color(0xFFF8FAFC),
                                                border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(if (isSmallScreen) 10.dp else 14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = promo.name.ifBlank { "Promo Diskon" },
                                                                fontSize = if (isSmallScreen) 13.sp else 14.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = interfamily,
                                                                color = Color(0xFF0F172A),
                                                                maxLines = 1,
                                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                            )
                                                            if (promo.endDate.isNotBlank()) {
                                                                Spacer(modifier = Modifier.height(2.dp))
                                                                Text(
                                                                    text = "Berlaku s/d ${promo.endDate}",
                                                                    fontSize = 11.sp,
                                                                    fontFamily = interfamily,
                                                                    color = Color(0xFF64748B)
                                                                )
                                                            }
                                                        }

                                                        Surface(
                                                            shape = RoundedCornerShape(20.dp),
                                                            color = Color(0xFFFEF2F2),
                                                            border = BorderStroke(1.dp, Color(0xFFFECACA))
                                                        ) {
                                                            Text(
                                                                text = discountPillText,
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = interfamily,
                                                                color = Color(0xFFDC2626),
                                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                            )
                                                        }
                                                    }

                                                    HorizontalDivider(
                                                        color = Color(0xFFF1F5F9),
                                                        thickness = 1.dp
                                                    )

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "Hemat per unit",
                                                            fontSize = 12.sp,
                                                            fontFamily = interfamily,
                                                            color = Color(0xFF64748B)
                                                        )
                                                        Text(
                                                            text = "-Rp ${formatRupiah(promoDiscountNominal)}",
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = interfamily,
                                                            color = Color(0xFF16A34A)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Diskon Produk",
                                                fontSize = 13.sp,
                                                fontFamily = interfamily,
                                                color = Color(0xFF475569)
                                            )

                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = Color.White,
                                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                            ) {
                                                Text(
                                                    text = "0% (Tidak aktif)",
                                                    fontSize = 12.sp,
                                                    fontFamily = interfamily,
                                                    color = Color(0xFF64748B),
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Visibilitas Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = null,
                                        tint = Color(0xFF4F46E5),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Visibilitas",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = interfamily,
                                        color = Color(0xFF0F172A)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PointOfSale,
                                            contentDescription = null,
                                            tint = Color(0xFF059669),
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Tampilkan di Kasir",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = interfamily,
                                                color = Color(0xFF0F172A)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Langsung muncul pada layar pemesanan kasir",
                                                fontSize = 11.sp,
                                                fontFamily = interfamily,
                                                color = Color(0xFF64748B)
                                            )
                                        }
                                        Switch(
                                            checked = produk.isVisibleInCashier,
                                            onCheckedChange = { viewModel.onVisibilityToggle(it) },
                                            modifier = Modifier.scale(0.75f),
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = Color(0xFF059669),
                                                uncheckedThumbColor = Color.White,
                                                uncheckedTrackColor = Color(0xFFE2E8F0)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. Ringkasan Penjualan Card (PERSIS SAMA TINGGI)
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        // Responsif: judul boleh menyusut (ellipsis) agar tidak menabrak "Bulan Ini" di HP 320dp
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BarChart,
                                            contentDescription = null,
                                            tint = Color(0xFF4F46E5),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Ringkasan Penjualan",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = interfamily,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }

                                    Text(
                                        text = "Bulan Ini",
                                        fontSize = 12.sp,
                                        fontFamily = interfamily,
                                        color = Color(0xFF94A3B8)
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Terjual Hari Ini",
                                                fontSize = 12.sp,
                                                fontFamily = interfamily,
                                                color = Color(0xFF64748B)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(verticalAlignment = Alignment.Bottom) {
                                                Text(
                                                    text = "${state.terjualHariIni}",
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = interfamily,
                                                    color = Color(0xFF0F172A)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "unit",
                                                    fontSize = 12.sp,
                                                    fontFamily = interfamily,
                                                    color = Color(0xFF64748B)
                                                )
                                            }
                                        }
                                    }

                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Total 30 Hari Terakhir",
                                                fontSize = 12.sp,
                                                fontFamily = interfamily,
                                                color = Color(0xFF64748B)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(verticalAlignment = Alignment.Bottom) {
                                                Text(
                                                    text = "${state.total30HariTerakhir}",
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = interfamily,
                                                    color = Color(0xFF0F172A)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "unit",
                                                    fontSize = 12.sp,
                                                    fontFamily = interfamily,
                                                    color = Color(0xFF64748B)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "Produk Tidak Ditemukan",
                            fontFamily = interfamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF1E293B)
                        )
                        Text(
                            text = "Produk dengan ID atau barcode tersebut tidak ditemukan dalam sistem.",
                            fontFamily = interfamily,
                            fontSize = 14.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Kembali", fontFamily = interfamily, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private fun formatRupiah(amount: Double): String {
    return try {
        NumberFormat.getNumberInstance(Locale("id", "ID")).format(amount.toLong())
    } catch (e: Exception) {
        "0"
    }
}

private fun navigateToEditProduk(context: Context, produk: Produk) {
    val intent = Intent(context, TambahProdukActivity::class.java).apply {
        putExtra("produkId", produk.id)
        putExtra("produkName", produk.name)
        putExtra("produkCostPrice", produk.costPrice.toString())
        putExtra("produkSellingPrice", produk.sellingPrice.toString())
        putExtra("produkPrice", produk.sellingPrice.toString())
        putExtra("produkStock", produk.stock.toString())
        putExtra("produkLowStockThreshold", produk.lowStockThreshold.toString())
        putExtra("produkCategoryId", produk.categoryId)
        putExtra("produkImageUrl", produk.imageUrl)
        putExtra("produkDiscount", produk.discount.toString())
        putExtra("produkDiscountType", produk.discountType)
        putExtra("produkBarcode", produk.barcode)
        putExtra("produkIsVisibleInCashier", produk.isVisibleInCashier)
        putExtra("produkArModelUrl", produk.arModelUrl)
        putExtra("produkArModelFileName", produk.arModelFileName)
    }
    context.startActivity(intent)
}

// ---- PREVIEW (aktifkan satu per satu untuk tes) ----
// import androidx.compose.ui.tooling.preview.Preview
//
// @Preview(name = "HP kecil 320x568", device = "spec:width=320dp,height=568dp", showBackground = true)
// @Preview(name = "HP standar 360x800", device = "spec:width=360dp,height=800dp", showBackground = true)
// @Preview(name = "HP besar 411x891", device = "spec:width=411dp,height=891dp", showBackground = true)
// @Preview(name = "Font besar", device = "spec:width=360dp,height=800dp", fontScale = 1.3f, showBackground = true)
// @Composable
// private fun DetailProdukScreenPreview() {
//     // Preview butuh ViewModel/Firebase, perlu composable stateless
//     DetailProdukScreen(
//         onBack = {},
//         produkId = /* dummy id produk */,
//         onEditProduk = null
//     )
// }

@com.ptpws.ikikasir.core.responsive.presentation.components.PhoneDevicePreviews
@androidx.compose.runtime.Composable
private fun DetailProdukScreenLocalPreview() {
    androidx.compose.material3.MaterialTheme {
        DetailProdukScreen(
            viewModel = com.ptpws.ikikasir.commond.PreviewDetailProdukProvider()
        )
    }
}
