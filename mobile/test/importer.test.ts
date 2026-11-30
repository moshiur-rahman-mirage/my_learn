import { strToU8, zipSync } from 'fflate'
import { describe, expect, it } from 'vitest'
import { confirmImport, previewImport } from '../src/data/importer'
import { parseSheet, type SheetData } from '../src/domain/importParser'
import { decode, parseCsv, readCsvText, readSpreadsheet } from '../src/domain/spreadsheet'
import { insertPlan } from './fixtures'
import { migratedDb } from './nodeDb'

const sheet = (rows: string[][], name = 'Sheet1'): SheetData => ({ name, rows })

describe('CSV reading', () => {
  it('handles quotes, doubled quotes, multi-line cells and trimming', () => {
    const rows = parseCsv('a, b ,"c, d"\n1,"say ""hi""","line1\nline2"\r\n\nx', ',')
    expect(rows).toEqual([['a', 'b', 'c, d'], ['1', 'say "hi"', 'line1\nline2'], [''], ['x']])
  })

  it('guesses semicolon and tab delimiters and drops the BOM', () => {
    expect(readCsvText('p', '﻿name;priority\nA;must').rows).toEqual([['name', 'priority'], ['A', 'must']])
    expect(readCsvText('p', 'name\tlevel\nA\t1').rows[1]).toEqual(['A', '1'])
  })

  it('falls back to Windows-1252 when the bytes are not UTF-8', () => {
    expect(decode(new Uint8Array([0x63, 0x61, 0x66, 0xe9]))).toBe('café')
    expect(decode(strToU8('café ✓'))).toBe('café ✓')
  })
})

describe('XLSX reading', () => {
  it('reads shared, inline, number and boolean cells of every sheet', () => {
    const files = {
      'xl/workbook.xml': strToU8('<workbook><sheets><sheet name="Road &amp; map" sheetId="1" r:id="rId1"/><sheet name="Empty" sheetId="2" r:id="rId2"/></sheets></workbook>'),
      'xl/_rels/workbook.xml.rels': strToU8('<Relationships><Relationship Id="rId1" Type="x" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="x" Target="/xl/worksheets/sheet2.xml"/></Relationships>'),
      'xl/sharedStrings.xml': strToU8('<sst><si><t>Phase</t></si><si><t>Topic</t></si><si><r><t>Bas</t></r><r><t xml:space="preserve">ics </t></r></si></sst>'),
      'xl/worksheets/sheet1.xml': strToU8(
        '<worksheet><sheetData><row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="C1" t="inlineStr"><is><t>Done</t></is></c></row>'
        + '<row r="3"><c r="A3" t="s"><v>2</v></c><c r="C3" t="b"><v>1</v></c><c r="D3"><v>2.5</v></c></row></sheetData></worksheet>'),
      'xl/worksheets/sheet2.xml': strToU8('<worksheet><sheetData/></worksheet>'),
    }
    const sheets = readSpreadsheet('plan.xlsx', zipSync(files))
    expect(sheets.map((s) => s.name)).toEqual(['Road & map', 'Empty'])
    expect(sheets[0].rows).toEqual([['Phase', 'Topic', 'Done'], [], ['Basics', '', 'TRUE', '2.5']])
    expect(sheets[1].rows).toEqual([])
  })

  it('refuses other file types', () => {
    expect(() => readSpreadsheet('plan.pdf', new Uint8Array())).toThrow(/Unsupported file type/)
  })
})

describe('import parser', () => {
  it('builds an outline from Phase | Topic columns and reuses repeated parents', () => {
    const p = parseSheet(sheet([
      ['Phase', 'Topic', 'Description', 'Done'],
      ['• Basics', '', 'start here', ''],
      ['Basics', 'Variables', '', 'yes'],
      ['', 'Loops', '', ''],
      ['Advanced', 'Generics', '', 'x'],
    ]))
    expect(p.errors).toEqual([])
    expect(p.roots.map((r) => r.name)).toEqual(['Basics', 'Advanced'])
    expect(p.roots[0].description).toBe('start here')
    expect(p.roots[0].children.map((c) => [c.name, c.type, c.completed])).toEqual([['Variables', 'TOPIC', true], ['Loops', 'TOPIC', false]])
    expect(p.stats).toEqual({ modules: 2, topics: 3, leafTopics: 3, completed: 2, notes: 0 })
  })

  it('reads the export layout (level column), notes and warnings', () => {
    const p = parseSheet(sheet([
      ['level', 'type', 'name', 'description', 'priority', 'completed', 'note'],
      ['1', 'MODULE', 'Core', '', 'must', 'TRUE', ''],
      ['2', '', 'DI', '', 'urgent', '', '# DI\n\n- one'],
      ['3', '', 'Deep', '', '', '', '<p>html</p>'],
      ['5', '', 'Too deep', '', '', '', ''],
      ['x', '', 'Bad', '', '', '', ''],
    ]))
    expect(p.errors).toEqual([{ row: 6, message: "Level 'x' is not a whole number of 1 or more" }])
    const core = p.roots[0]
    expect(core.priority).toBe('MUST')
    expect(core.completed).toBe(false) // a module's tick is dropped
    expect(core.children[0].note).toBe('# DI\n\n- one')
    expect(core.children[0].noteFormat).toBe('MARKDOWN')
    expect(core.children[0].children[0].noteFormat).toBe('HTML')
    expect(p.warnings.map((w) => w.message)).toContain("Unknown priority 'urgent' ignored (use Must, Should or Nice)")
    expect(p.warnings.map((w) => w.message)).toContain("'Too deep' skips a level; added under 'Deep'")
    expect(p.stats.notes).toBe(2)
  })

  it('reports a missing header row', () => {
    const p = parseSheet(sheet([['foo', 'bar'], ['1', '2']]))
    expect(p.errors[0].message).toMatch(/No header row found/)
  })

  it('applies column role overrides', () => {
    const p = parseSheet(sheet([['Thing', 'Info'], ['A', 'about A']]), { headerRow: 1, columnRoles: ['LEVEL', 'DESCRIPTION'] })
    expect(p.roots[0]).toMatchObject({ name: 'A', description: 'about A' })
  })
})

describe('import into the phone database', () => {
  const csv = (text: string) => [readCsvText('roadmap', text)]

  it('creates a new plan with items, ticks and notes, and detects a re-import', async () => {
    const db = await migratedDb()
    const sheets = csv('level,name,completed,content\n1,Spring,,\n2,Beans,TRUE,"# Beans\n\nQ: What is a bean?\nA: A managed object"\n2,Scopes,,')
    const preview = await previewImport(db, 'roadmap.csv', sheets, {})
    expect(preview.canImport).toBe(true)
    expect(preview.duplicateOf).toBeNull()

    const [plan] = await confirmImport(db, 'roadmap.csv', sheets, {}, { kind: 'new', name: 'Spring plan' }, false)
    expect(plan).toMatchObject({ planName: 'Spring plan', itemsCreated: 3 })
    const items = await db.all<{ name: string; parent: string | null; is_completed: number; display_order: number; external_id: string }>(
      `SELECT i.name, p.name AS parent, i.is_completed, i.display_order, i.external_id FROM learning_item i
       LEFT JOIN learning_item p ON p.id = i.parent_id WHERE i.plan_id = ? ORDER BY i.id`, [plan.planId])
    expect(items.map((i) => [i.name, i.parent, i.is_completed, i.display_order])).toEqual([
      ['Spring', null, 0, 0], ['Beans', 'Spring', 1, 0], ['Scopes', 'Spring', 0, 1]])
    expect(items.every((i) => /^[0-9a-f-]{36}$/.test(i.external_id))).toBe(true)
    expect((await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM flashcard'))!.n).toBe(1) // derived from the note
    expect((await db.first<{ n: number }>("SELECT COUNT(*) AS n FROM sync_change WHERE entity = 'item' AND origin IS NULL"))!.n).toBe(3)

    const again = await previewImport(db, 'roadmap.csv', sheets, {})
    expect(again.duplicateOf?.planName).toBe('Spring plan')
    await expect(confirmImport(db, 'roadmap.csv', sheets, {}, { kind: 'new', name: 'Copy' }, false)).rejects.toThrow(/already imported/)
    const [copy] = await confirmImport(db, 'roadmap.csv', sheets, {}, { kind: 'new', name: 'Copy' }, true)
    expect(copy.itemsCreated).toBe(3)
  })

  it('appends to an existing plan after its root items', async () => {
    const db = await migratedDb()
    const planId = await insertPlan(db, 'Existing')
    await db.run("INSERT INTO learning_item (external_id, plan_id, item_type, name, display_order, version, created_at, updated_at) VALUES ('a', ?, 'TOPIC', 'Old', 0, 0, 'x', 'x')", [planId])
    const [r] = await confirmImport(db, 'more.csv', csv('name\nNew one\nNew two'), {}, { kind: 'existing', planId }, false)
    expect(r.itemsCreated).toBe(2)
    const order = await db.all<{ name: string }>('SELECT name FROM learning_item WHERE plan_id = ? ORDER BY display_order', [planId])
    expect(order.map((o) => o.name)).toEqual(['Old', 'New one', 'New two'])
  })

  it('refuses an edited export whose ids already exist, and a sheet with errors', async () => {
    const db = await migratedDb()
    const planId = await insertPlan(db, 'P')
    const id = '0b6e2f8a-1111-4222-8333-444455556666'
    await db.run("INSERT INTO learning_item (external_id, plan_id, item_type, name, display_order, version, created_at, updated_at) VALUES (?, ?, 'TOPIC', 'X', 0, 0, 'x', 'x')", [id, planId])
    const preview = await previewImport(db, 'e.csv', csv(`id,name\n${id},X`), {})
    expect(preview.canImport).toBe(false)
    expect(preview.errors[0].message).toMatch(/already exist/)
    await expect(confirmImport(db, 'e.csv', csv(`id,name\n${id},X`), {}, { kind: 'new', name: 'Q' }, false)).rejects.toThrow(/error/)
    expect((await db.first<{ n: number }>("SELECT COUNT(*) AS n FROM learning_plan WHERE name = 'Q'"))!.n).toBe(0)
  })

  it('imports every sheet of a workbook as its own plan', async () => {
    const db = await migratedDb()
    const sheets = [sheet([['name'], ['A']], 'First'), sheet([], 'Blank'), sheet([['name'], ['B'], ['C']], 'Second')]
    const plans = await confirmImport(db, 'w.xlsx', sheets, {}, { kind: 'allSheets' }, false)
    expect(plans.map((p) => [p.planName, p.itemsCreated])).toEqual([['First', 1], ['Second', 2]])
  })
})
