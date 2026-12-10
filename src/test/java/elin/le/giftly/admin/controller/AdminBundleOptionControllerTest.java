package elin.le.giftly.admin.controller;

import elin.le.giftly.admin.service.AdminBundleOptionService;
import elin.le.giftly.product.dto.BundleComponentResponse;
import elin.le.giftly.product.dto.BundleOptionGroupResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminBundleOptionControllerTest {

    @Mock
    private AdminBundleOptionService service;
    @InjectMocks
    private AdminBundleOptionController controller;

    @Test
    void delegatesBundleOptionAndComponentEndpoints() {
        UUID groupId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        UUID componentId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        when(service.getAllBundleOptionGroups()).thenReturn(List.of());
        when(service.getBundleOptionGroupsByVariantId(variantId)).thenReturn(List.of());
        when(service.getAllBundleComponents()).thenReturn(List.of());
        when(service.getBundleComponentsByVariantId(variantId)).thenReturn(List.of());

        assertEquals(HttpStatus.CREATED, controller.createBundleOptionGroup(null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.updateBundleOptionGroup(groupId, null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.deleteBundleOptionGroup(groupId).getStatusCode());
        assertEquals(HttpStatus.OK, controller.deleteBundleOption(optionId).getStatusCode());
        assertEquals(HttpStatus.CREATED, controller.createBundleComponent(null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.deleteBundleComponent(componentId).getStatusCode());
        assertEquals(HttpStatus.OK, controller.updateBundleComponent(componentId, null).getStatusCode());
        assertEquals(List.<BundleOptionGroupResponse>of(), controller.getAllBundleOptionGroups().getBody().getData());
        assertEquals(List.<BundleOptionGroupResponse>of(),
                controller.getBundleOptionGroupsByVariant(variantId).getBody().getData());
        assertEquals(List.<BundleComponentResponse>of(), controller.getAllBundleComponents().getBody().getData());
        assertEquals(List.<BundleComponentResponse>of(),
                controller.getBundleComponentsByVariant(variantId).getBody().getData());

        verify(service).createBundleOptionGroup(null);
        verify(service).updateBundleOptionGroup(groupId, null);
        verify(service).deleteBundleOptionGroup(groupId);
        verify(service).deleteBundleOption(optionId);
        verify(service).createBundleComponent(null);
        verify(service).deleteBundleComponent(componentId);
        verify(service).updateBundleComponent(componentId, null);
        verify(service).getBundleOptionGroupsByVariantId(variantId);
        verify(service).getBundleComponentsByVariantId(variantId);
    }
}