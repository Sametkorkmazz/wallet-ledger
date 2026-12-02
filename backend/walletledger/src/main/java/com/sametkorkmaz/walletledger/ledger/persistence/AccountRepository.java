package com.sametkorkmaz.walletledger.ledger.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

interface AccountRepository extends JpaRepository<AccountEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select a from AccountEntity a where a.id in :list")
    Collection<AccountEntity> findAllByIdWithLock(List<UUID> list);
}
