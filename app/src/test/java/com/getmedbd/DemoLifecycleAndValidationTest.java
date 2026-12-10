package com.getmedbd;

import static org.junit.Assert.*;

import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.core.validation.Validator;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Delivery;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Order;
import com.getmedbd.portals.rider.data.RiderRepository;
import org.junit.Test;

/**
 * Verifies Validator rules, Currency formatting, Guest-to-Customer cart state preservation,
 * Multi-vendor Cart & Coupon calculations, and End-to-End Customer -> Pharmacy -> Rider lifecycle.
 */
public class DemoLifecycleAndValidationTest {

    @Test
    public void validatorRules_bangladeshPhonesAndEmails() {
        assertTrue(Validator.isValidBangladeshPhone("01712449820"));
        assertTrue(Validator.isValidBangladeshPhone("+8801819332104"));
        assertFalse(Validator.isValidBangladeshPhone("12345"));
        assertTrue(Validator.isValidEmail("naim@getmedibd.com"));
        assertFalse(Validator.isValidEmail("invalid-email"));
        assertTrue(Validator.isValidPassword("getmedibd"));
        assertFalse(Validator.isValidPassword("123"));

        assertEquals("naim@getmedibd.com", Validator.normalizeEmail("  Naim@GetMediBD.com "));
        assertEquals("+8801712449820", Validator.normalizeBangladeshE164("01712-449820"));
        assertEquals("+8801819332104", Validator.normalizeBangladeshE164("+880 1819 332104"));
        assertNull(Validator.normalizeBangladeshE164("abc12345678"));
        assertNull(Validator.normalizeBangladeshE164("+8801112345678"));
        assertTrue(Validator.isStrongPassword("GetMedi2026"));
        assertFalse(Validator.isStrongPassword("abcdefg"));
        assertEquals("na***@getmedibd.com", Validator.maskEmail("naim@getmedibd.com"));
    }

    @Test
    public void currencyFormatting_usesBdtSymbol() {
        String formatted = CurrencyUtils.formatBdt(185.0);
        assertTrue(formatted.contains("৳"));
        assertTrue(formatted.contains("185"));
    }

    @Test
    public void guestCartPreservation_andLogoutClearing() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        repo.clearPrivateSessionState(false);
        assertEquals(0, repo.getCartTotalCount());

        Medicine m1 = repo.getMedicineById("m1");
        assertNotNull(m1);
        repo.addToCart(m1, "p1", "1 Vial", 185, 2);
        assertEquals(2, repo.getCartTotalCount());

        // Preserved during Guest -> Customer sign-in transition
        repo.clearPrivateSessionState(true);
        assertEquals(2, repo.getCartTotalCount());

        // Cleared cleanly on explicit sign-out
        repo.clearPrivateSessionState(false);
        assertEquals(0, repo.getCartTotalCount());
    }

    @Test
    public void checkoutToPharmacyToRider_lifecycleSyncsAcrossPortals() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        repo.clearPrivateSessionState(false);
        Medicine m1 = repo.getMedicineById("m1");
        assertNotNull(m1);
        repo.addToCart(m1, "p1", "1 Vial", 185, 2);
        assertTrue(repo.applyCoupon("MEDI10"));
        assertTrue(repo.getCartDiscount() > 0);

        Order order = repo.placeDemoOrder("COD", false, "ASAP", "");
        assertNotNull(order);
        assertEquals(0, repo.getCartTotalCount());

        // Pharmacy marks Ready for Rider -> pushes to RiderRepository available queue
        repo.updateOrderStatus(order.getId(), "Ready for Rider", "Lazz Pharma");
        RiderRepository riderRepo = RiderRepository.getInstance();

        Delivery queued = null;
        for (Delivery d : riderRepo.getAvailableRequests()) {
            if (order.getId().equals(d.getOrderId())) {
                queued = d;
                break;
            }
        }
        assertNotNull(queued);
    }
}
