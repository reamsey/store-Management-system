package com.storesaas.sales.common.application;

import com.storesaas.sales.common.api.SalesDtos.ReceiptDto;
import com.storesaas.sales.common.api.SalesDtos.SaleOrderDto;
import com.storesaas.sales.common.api.SalesDtos.SaleOrderLineDto;
import com.storesaas.sales.common.api.SalesDtos.SalesReturnDto;
import com.storesaas.sales.common.api.SalesDtos.SalesReturnLineDto;
import com.storesaas.sales.common.api.SalesDtos.ShiftDto;
import com.storesaas.sales.order.domain.SaleOrder;
import com.storesaas.sales.order.domain.SaleOrderLine;
import com.storesaas.sales.receipt.domain.Receipt;
import com.storesaas.sales.returns.domain.SalesReturn;
import com.storesaas.sales.returns.domain.SalesReturnLine;
import com.storesaas.sales.shift.domain.CashierShift;
import org.mapstruct.Mapper;

@Mapper
public interface SalesMapper {

    ShiftDto toShiftDto(CashierShift entity);

    SaleOrderDto toOrderDto(SaleOrder entity);

    SaleOrderLineDto toOrderLineDto(SaleOrderLine entity);

    ReceiptDto toReceiptDto(Receipt entity);

    SalesReturnDto toReturnDto(SalesReturn entity);

    SalesReturnLineDto toReturnLineDto(SalesReturnLine entity);
}
