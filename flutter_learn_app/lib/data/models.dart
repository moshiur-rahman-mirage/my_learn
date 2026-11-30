class LearningPlan {
  const LearningPlan({
    required this.id,
    required this.externalId,
    required this.name,
    required this.description,
    required this.status,
    required this.targetDate,
    required this.version,
    required this.topicCount,
    required this.completedCount,
  });

  final int id;
  final String externalId;
  final String name;
  final String? description;
  final String status;
  final String? targetDate;
  final int version;
  final int topicCount;
  final int completedCount;

  double get progress => topicCount == 0 ? 0 : completedCount / topicCount;
}

class LearningItem {
  const LearningItem({
    required this.id,
    required this.externalId,
    required this.planId,
    required this.parentId,
    required this.type,
    required this.name,
    required this.description,
    required this.priority,
    required this.completed,
    required this.completedAt,
    required this.displayOrder,
    required this.createdAt,
    required this.updatedAt,
    required this.version,
    required this.children,
    required this.hasNotes,
    required this.flashcardCount,
  });

  final int id;
  final String externalId;
  final int planId;
  final int? parentId;
  final String type;
  final String name;
  final String? description;
  final String? priority;
  final bool completed;
  final String? completedAt;
  final int displayOrder;
  final String createdAt;
  final String updatedAt;
  final int version;
  final List<LearningItem> children;
  final bool hasNotes;
  final int flashcardCount;

  bool get isTopic => type == 'TOPIC';
  bool get isLeaf => children.isEmpty;

  factory LearningItem.fromMap(
    Map<String, Object?> row,
    List<LearningItem> children,
  ) {
    return LearningItem(
      id: row['id'] as int,
      externalId: row['external_id'] as String,
      planId: row['plan_id'] as int,
      parentId: row['parent_id'] as int?,
      type: row['item_type'] as String,
      name: row['name'] as String,
      description: row['description'] as String?,
      priority: row['priority'] as String?,
      completed: (row['is_completed'] as int) == 1,
      completedAt: row['completed_at'] as String?,
      displayOrder: row['display_order'] as int,
      createdAt: row['created_at'] as String,
      updatedAt: row['updated_at'] as String,
      version: row['version'] as int? ?? 0,
      children: children,
      hasNotes: row['has_notes'] == 1,
      flashcardCount: row['flashcard_count'] as int? ?? 0,
    );
  }
}
