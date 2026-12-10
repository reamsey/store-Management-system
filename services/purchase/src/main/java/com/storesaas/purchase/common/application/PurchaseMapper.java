package com.storesaas.purchase.common.application;

import com.storesaas.purchase.common.api.PurchaseDtos.GoodsReceiptDto;
import com.storesaas.purchase.common.api.PurchaseDtos.GoodsReceiptLineDto;
import com.storesaas.purchase.common.api.PurchaseDtos.PurchaseOrderDto;
import com.storesaas.purchase.common.api.PurchaseDtos.PurchaseOrderLineDto;
import com.storesaas.purchase.common.api.PurchaseDtos.PurchaseReturnDto;
import com.storesaas.purchase.common.api.PurchaseDtos.PurchaseReturnLineDto;
import com.storesaas.purchase.order.domain.PurchaseOrder;
import com.storesaas.purchase.order.domain.PurchaseOrderLine;
import com.storesaas.purchase.receipt.domain.GoodsReceipt;
import com.storesaas.purchase.receipt.domain.GoodsReceiptLine;
import com.storesaas.purchase.returns.domain.PurchaseReturn;
import com.storesaas.purchase.returns.domain.PurchaseReturnLine;
import org.mapstruct.Mapper;

@Mapper
public interface PurchaseMapper {

    PurchaseOrderDto toOrderDto(PurchaseOrder entity);

    PurchaseOrderLineDto toOrderLineDto(PurchaseOrderLine entity);

    GoodsReceiptDto toReceiptDto(GoodsReceipt entity);

    GoodsReceiptLineDto toReceiptLineDto(GoodsReceiptLine entity);

    PurchaseReturnDto toReturnDto(PurchaseReturn entity);

    PurchaseReturnLineDto toReturnLineDto(PurchaseReturnLine entity);
}
