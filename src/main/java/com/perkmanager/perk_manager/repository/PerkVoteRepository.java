package com.perkmanager.perk_manager.repository;

import com.perkmanager.perk_manager.model.PerkVote;
import com.perkmanager.perk_manager.model.PerkVoteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PerkVoteRepository extends JpaRepository<PerkVote, PerkVoteId> {
    List<PerkVote> findByPerkIdIn(Collection<Long> perkIds);
    Optional<PerkVote> findByUserIdAndPerkId(Long userId, Long perkId);
    // Reputation: upvotes minus downvotes on perks the user posted.
    // The author's own votes on their own perks are left out.
    @Query("select coalesce(sum(v.value), 0L) from PerkVote v "
            + "where v.perk.createdBy.id = :userId and v.user.id <> :userId")
    long reputationOf(@Param("userId") Long userId);
}
