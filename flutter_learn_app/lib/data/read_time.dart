import 'dart:math';

import 'package:html/parser.dart' as html_parser;

class ShortReadCandidate {
  const ShortReadCandidate({
    required this.itemId,
    required this.name,
    required this.planName,
    required this.parentName,
    required this.minutes,
    required this.wordCount,
  });

  final int itemId;
  final String name;
  final String planName;
  final String? parentName;
  final int minutes;
  final int wordCount;

  static ShortReadCandidate fromRow(Map<String, Object?> row) {
    final content = row['content'] as String;
    final format = row['format'] as String;
    final plain = format == 'HTML'
        ? html_parser.parseFragment(content).text ?? ''
        : content
              .replaceAll(RegExp(r'```[\s\S]*?```|~~~[\s\S]*?~~~'), ' ')
              .replaceAll(RegExp(r'!\[([^\]]*)\]\([^)]+\)'), r'$1')
              .replaceAll(RegExp(r'\[([^\]]+)\]\([^)]+\)'), r'$1')
              .replaceAll(RegExp(r'[#>*_~`]'), ' ');
    final words = RegExp(
      r"[\p{L}\p{N}]+(?:['’][\p{L}\p{N}]+)*",
      unicode: true,
    ).allMatches(plain).length;
    return ShortReadCandidate(
      itemId: row['id'] as int,
      name: row['name'] as String,
      planName: row['plan_name'] as String,
      parentName: row['parent_name'] as String?,
      minutes: words == 0 ? 0 : max(1, (words / 180).ceil()),
      wordCount: words,
    );
  }
}

List<ShortReadCandidate> recommendRandomShortReads(
  List<ShortReadCandidate> candidates,
  int budget, {
  int? previousFirstId,
  Random? random,
}) {
  if (budget <= 0) return [];
  final shuffled = candidates
      .where(
        (candidate) => candidate.minutes > 0 && candidate.minutes <= budget,
      )
      .toList();
  final rng = random ?? Random();
  for (var index = shuffled.length - 1; index > 0; index--) {
    final other = rng.nextInt(index + 1);
    final value = shuffled[index];
    shuffled[index] = shuffled[other];
    shuffled[other] = value;
  }
  if (shuffled.isEmpty) return [];
  final first = shuffled.firstWhere(
    (candidate) => candidate.itemId != previousFirstId,
    orElse: () => shuffled.first,
  );
  final rest = shuffled
      .where((candidate) => candidate.itemId != first.itemId)
      .toList();
  final remaining = _fit(rest, budget - first.minutes);
  return [first, ...remaining];
}

List<ShortReadCandidate> _fit(List<ShortReadCandidate> candidates, int budget) {
  if (budget <= 0) return [];
  final best = List<List<ShortReadCandidate>?>.filled(budget + 1, null);
  best[0] = [];
  for (final candidate in candidates) {
    if (candidate.minutes <= 0 || candidate.minutes > budget) continue;
    for (var total = budget - candidate.minutes; total >= 0; total--) {
      final current = best[total];
      final next = total + candidate.minutes;
      if (current != null && best[next] == null) {
        best[next] = [...current, candidate];
      }
    }
  }
  for (var total = budget; total > 0; total--) {
    if (best[total] != null) return best[total]!;
  }
  return [];
}
