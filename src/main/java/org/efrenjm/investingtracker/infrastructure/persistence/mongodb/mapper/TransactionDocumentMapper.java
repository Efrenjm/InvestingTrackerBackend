package org.efrenjm.investingtracker.infrastructure.persistence.mongodb.mapper;

import org.bson.types.ObjectId;
import org.efrenjm.investingtracker.domain.model.transaction.AccountAllocation;
import org.efrenjm.investingtracker.domain.model.transaction.Transaction;
import org.efrenjm.investingtracker.infrastructure.persistence.mongodb.document.TransactionDocument;

import java.util.ArrayList;
import java.util.List;

public final class TransactionDocumentMapper {
	private TransactionDocumentMapper() {
	}

	public static Transaction toDomain(TransactionDocument doc) {
		if (doc == null) {
			return null;
		}
		return Transaction.builder()
				.id(doc.getId() != null ? doc.getId().toHexString() : null)
				.name(doc.getName())
				.description(doc.getDescription())
				.type(doc.getType())
				.fromAccounts(toDomainAllocations(doc.getFromAccounts()))
				.toAccounts(toDomainAllocations(doc.getToAccounts()))
				.totalAmount(doc.getTotalAmount())
				.categories(doc.getCategories() != null ? new ArrayList<>(doc.getCategories()) : new ArrayList<>())
				.transactionDate(doc.getTransactionDate())
				.createdAt(doc.getCreatedAt())
				.updatedAt(doc.getUpdatedAt())
				.build();
	}

	public static TransactionDocument toDocument(Transaction domain) {
		if (domain == null) {
			return null;
		}
		return TransactionDocument.builder()
				.id(toObjectIdOrNull(domain.getId()))
				.name(domain.getName())
				.description(domain.getDescription())
				.type(domain.getType())
				.fromAccounts(toDocAllocations(domain.getFromAccounts()))
				.toAccounts(toDocAllocations(domain.getToAccounts()))
				.totalAmount(domain.getTotalAmount())
				.categories(domain.getCategories() != null ? new ArrayList<>(domain.getCategories()) : new ArrayList<>())
				.transactionDate(domain.getTransactionDate())
				.createdAt(domain.getCreatedAt())
				.updatedAt(domain.getUpdatedAt())
				.build();
	}

	private static List<AccountAllocation> toDomainAllocations(List<TransactionDocument.AccountAllocationSubDocument> list) {
		if (list == null) {
			return new ArrayList<>();
		}
		return new ArrayList<>(list.stream()
				.map(a -> new AccountAllocation(a.getAccount() != null ? a.getAccount().toHexString() : null, a.getAmount()))
				.toList());
	}

	private static List<TransactionDocument.AccountAllocationSubDocument> toDocAllocations(List<AccountAllocation> list) {
		if (list == null) {
			return new ArrayList<>();
		}
		return new ArrayList<>(list.stream()
				.map(a -> TransactionDocument.AccountAllocationSubDocument.builder()
						.account(toObjectIdOrNull(a.getAccountId()))
						.amount(a.getAmount())
						.build())
				.toList());
	}

	private static ObjectId toObjectIdOrNull(String id) {
		return (id != null && ObjectId.isValid(id)) ? new ObjectId(id) : null;
	}
}
