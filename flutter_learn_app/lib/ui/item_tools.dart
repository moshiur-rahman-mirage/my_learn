import 'package:material_ui/material_ui.dart';
import 'package:url_launcher/url_launcher.dart';

import '../data/app_database.dart';

void _reportError(BuildContext context, Object error) {
  ScaffoldMessenger.of(context)
      .showSnackBar(SnackBar(content: Text(error.toString())));
}

class ConfidenceCard extends StatelessWidget {
  const ConfidenceCard({
    required this.database,
    required this.itemId,
    required this.level,
    super.key,
  });

  final AppDatabase database;
  final int itemId;
  final int? level;
  static const labels = ['Shaky', 'Unsure', 'OK', 'Good', 'Solid'];

  @override
  Widget build(BuildContext context) => Card(
    child: Padding(
      padding: const EdgeInsets.all(14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'How well do you know it?${level == null ? '' : ' · ${labels[level! - 1]}'}',
            style: Theme.of(context).textTheme.titleMedium,
          ),
          const SizedBox(height: 10),
          Row(
            children: [
              for (var value = 1; value <= 5; value++)
                Expanded(
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 2),
                    child: ChoiceChip(
                      label: Center(child: Text('$value')),
                      selected: level == value,
                      onSelected: (_) async {
                        try {
                          await database.rateConfidence(
                            itemId,
                            level == value ? null : value,
                          );
                        } catch (error) {
                          if (context.mounted) _reportError(context, error);
                        }
                      },
                    ),
                  ),
                ),
            ],
          ),
          if (level != null)
            TextButton(
              onPressed: () async {
                try {
                  await database.rateConfidence(itemId, null);
                } catch (error) {
                  if (context.mounted) _reportError(context, error);
                }
              },
              child: const Text('Clear rating'),
            ),
        ],
      ),
    ),
  );
}

class TimeCard extends StatelessWidget {
  const TimeCard({
    required this.database,
    required this.itemId,
    required this.itemName,
    required this.minutes,
    super.key,
  });

  final AppDatabase database;
  final int itemId;
  final String itemName;
  final int minutes;

  @override
  Widget build(BuildContext context) => Card(
    child: Padding(
      padding: const EdgeInsets.all(14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Time spent · ${minutes < 60 ? '$minutes min' : '${minutes ~/ 60} h ${minutes % 60 == 0 ? '' : '${minutes % 60} min'}'}',
            style: Theme.of(context).textTheme.titleMedium,
          ),
          const SizedBox(height: 10),
          Wrap(
            spacing: 8,
            children: [
              for (final amount in const [15, 25, 50])
                OutlinedButton(
                  onPressed: () async {
                    try {
                      await database.logTime(itemId, amount);
                    } catch (error) {
                      if (context.mounted) _reportError(context, error);
                    }
                  },
                  child: Text('+$amount min'),
                ),
            ],
          ),
          FutureBuilder<Map<String, Object?>?>(
            future: database.pomodoro(),
            builder: (context, snapshot) {
              final running = snapshot.data;
              if (snapshot.hasError) {
                return Text('Timer error: ${snapshot.error}');
              }
              return FilledButton.tonalIcon(
                onPressed: running != null
                    ? null
                    : () async {
                        try {
                          await database.startPomodoro(itemId, itemName);
                        } catch (error) {
                          if (context.mounted) _reportError(context, error);
                        }
                      },
                icon: const Icon(Icons.timer_outlined),
                label: Text(
                  running == null
                      ? 'Start a 25-minute focus session'
                      : running['itemId'] == itemId
                      ? 'Focus timer running…'
                      : 'Timer running on “${running['itemName']}”',
                ),
              );
            },
          ),
          if (minutes > 0) ...[
            const Divider(),
            FutureBuilder<List<Map<String, Object?>>>(
              future: database.timeEntries(itemId),
              builder: (context, snapshot) {
                if (snapshot.hasError) return Text('${snapshot.error}');
                final entries = snapshot.data ?? const [];
                return Column(
                  children: [
                    for (final entry in entries.take(5))
                      ListTile(
                        dense: true,
                        contentPadding: EdgeInsets.zero,
                        title: Text('${entry['minutes']} minutes'),
                        subtitle: Text('${entry['logged_at']}'),
                        trailing: IconButton(
                          tooltip: 'Delete time entry',
                          icon: const Icon(Icons.delete_outline),
                          onPressed: () async {
                            try {
                              await database.deleteTimeEntry(
                                entry['id'] as int,
                              );
                            } catch (error) {
                              if (context.mounted) _reportError(context, error);
                            }
                          },
                        ),
                      ),
                  ],
                );
              },
            ),
          ],
        ],
      ),
    ),
  );
}

class TagsCard extends StatefulWidget {
  const TagsCard({
    required this.database,
    required this.itemId,
    required this.tags,
    required this.knownTags,
    super.key,
  });

  final AppDatabase database;
  final int itemId;
  final List<String> tags;
  final List<String> knownTags;

  @override
  State<TagsCard> createState() => _TagsCardState();
}

class _TagsCardState extends State<TagsCard> {
  final _tag = TextEditingController();

  @override
  void dispose() {
    _tag.dispose();
    super.dispose();
  }

  Future<void> _save(List<String> next) async {
    try {
      await widget.database.setTags(widget.itemId, next);
      _tag.clear();
    } catch (error) {
      if (mounted) _reportError(context, error);
    }
  }

  @override
  Widget build(BuildContext context) {
    final existing = widget.tags.map((tag) => tag.toLowerCase()).toSet();
    final query = _tag.text
        .trim()
        .replaceFirst(RegExp(r'^#'), '')
        .toLowerCase();
    final suggestions = widget.knownTags
        .where(
          (tag) =>
              !existing.contains(tag.toLowerCase()) &&
              (query.isEmpty || tag.toLowerCase().startsWith(query)),
        )
        .take(6);
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('Tags', style: Theme.of(context).textTheme.titleMedium),
            Wrap(
              spacing: 6,
              children: [
                for (final tag in widget.tags)
                  InputChip(
                    label: Text('#$tag'),
                    onDeleted: () => _save(
                      widget.tags.where((value) => value != tag).toList(),
                    ),
                  ),
              ],
            ),
            TextField(
              controller: _tag,
              decoration: InputDecoration(
                labelText: 'Add a tag',
                suffixIcon: IconButton(
                  onPressed: () {
                    if (_tag.text.trim().isNotEmpty) {
                      _save([...widget.tags, _tag.text]);
                    }
                  },
                  icon: const Icon(Icons.add),
                ),
              ),
              onChanged: (_) => setState(() {}),
              onSubmitted: (value) {
                if (value.trim().isNotEmpty) _save([...widget.tags, value]);
              },
            ),
            Wrap(
              spacing: 6,
              children: [
                for (final tag in suggestions)
                  ActionChip(
                    label: Text('+ $tag'),
                    onPressed: () => _save([...widget.tags, tag]),
                  ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

class LinksCard extends StatefulWidget {
  const LinksCard({
    required this.database,
    required this.itemId,
    required this.links,
    super.key,
  });

  final AppDatabase database;
  final int itemId;
  final List<Map<String, Object?>> links;

  @override
  State<LinksCard> createState() => _LinksCardState();
}

class _LinksCardState extends State<LinksCard> {
  final _url = TextEditingController();
  final _title = TextEditingController();

  @override
  void dispose() {
    _url.dispose();
    _title.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Card(
    child: Padding(
      padding: const EdgeInsets.all(14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text('Links', style: Theme.of(context).textTheme.titleMedium),
          for (final link in widget.links)
            ListTile(
              contentPadding: EdgeInsets.zero,
              leading: const Icon(Icons.open_in_new),
              title: Text(
                (link['title'] as String?)?.isNotEmpty == true
                    ? link['title'] as String
                    : link['url'] as String,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
              ),
              onTap: () async {
                try {
                  final uri = Uri.parse(link['url'] as String);
                  if (!await launchUrl(
                    uri,
                    mode: LaunchMode.externalApplication,
                  )) {
                    throw StateError('No app could open this link.');
                  }
                } catch (error) {
                  if (context.mounted) _reportError(context, error);
                }
              },
              trailing: IconButton(
                tooltip: 'Remove link',
                icon: const Icon(Icons.delete_outline),
                onPressed: () async {
                  try {
                    await widget.database.deleteLink(link['id'] as int);
                  } catch (error) {
                    if (context.mounted) _reportError(context, error);
                  }
                },
              ),
            ),
          TextField(
            controller: _url,
            keyboardType: TextInputType.url,
            onChanged: (_) => setState(() {}),
            decoration: const InputDecoration(
              labelText: 'Web address',
              hintText: 'https://…',
            ),
          ),
          if (_url.text.trim().isNotEmpty)
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _title,
                    decoration: const InputDecoration(
                      labelText: 'Title (optional)',
                    ),
                  ),
                ),
                IconButton(
                  tooltip: 'Add link',
                  onPressed: () async {
                    try {
                      await widget.database.addLink(
                        widget.itemId,
                        _url.text,
                        _title.text,
                      );
                      _url.clear();
                      _title.clear();
                      setState(() {});
                    } catch (error) {
                      if (context.mounted) _reportError(context, error);
                    }
                  },
                  icon: const Icon(Icons.add_circle),
                ),
              ],
            ),
        ],
      ),
    ),
  );
}
