package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.form.PerkForm;
import com.perkmanager.perk_manager.model.DiscountType;
import com.perkmanager.perk_manager.repository.MembershipRepository;
import com.perkmanager.perk_manager.repository.PerkRepository;
import com.perkmanager.perk_manager.repository.PerkVoteRepository;
import com.perkmanager.perk_manager.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PerkServiceValidationTest {

    @Mock private PerkRepository perkRepository;
    @Mock private MembershipRepository membershipRepository;
    @Mock private PerkVoteRepository voteRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private PerkService perkService;

    private PerkForm validForm() {
        PerkForm form = new PerkForm();
        form.setTitle("10% off groceries");
        form.setProductName("Groceries");
        form.setDescription("A valid test description.");
        form.setDiscountType(DiscountType.PERCENTAGE);
        form.setDiscountValue(new BigDecimal("10.00"));
        form.setGeographicArea("Ontario");
        form.setMembershipId(1L);
        return form;
    }

    @Test
    void rejectsOverlongTitleBeforeDatabaseLookup() {
        PerkForm form = validForm();
        form.setTitle("T".repeat(101));
        assertThrows(IllegalArgumentException.class, () -> perkService.createPerk(form));
        verify(membershipRepository, never()).findById(1L);
        verify(perkRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsOverlongOptionalDescriptionAndArea() {
        PerkForm descriptionForm = validForm();
        descriptionForm.setDescription("D".repeat(2001));
        assertThrows(IllegalArgumentException.class, () -> perkService.createPerk(descriptionForm));

        PerkForm areaForm = validForm();
        areaForm.setGeographicArea("A".repeat(101));
        assertThrows(IllegalArgumentException.class, () -> perkService.createPerk(areaForm));

        verify(membershipRepository, never()).findById(1L);
    }

    @Test
    void rejectsDiscountValuesThatExceedDatabasePrecision() {
        PerkForm form = validForm();
        form.setDiscountValue(new BigDecimal("123456789.00"));
        assertThrows(IllegalArgumentException.class, () -> perkService.createPerk(form));
        verify(membershipRepository, never()).findById(1L);
    }

    @Test
    void rejectsMoreThanTwoDecimalPlaces() {
        PerkForm form = validForm();
        form.setDiscountValue(new BigDecimal("10.001"));
        assertThrows(IllegalArgumentException.class, () -> perkService.createPerk(form));
        verify(membershipRepository, never()).findById(1L);
    }

    @Test
    void rejectsNonPositiveMembershipIds() {
        PerkForm form = validForm();
        form.setMembershipId(0L);
        assertThrows(IllegalArgumentException.class, () -> perkService.createPerk(form));
        verify(membershipRepository, never()).findById(0L);
    }
}
