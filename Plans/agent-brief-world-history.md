# Brief: World History study guide (for agents)

You write Markdown source files in `Plans/guide-world-history/` that `Plans/build_plan_csv.py` turns into
`world-history-plan.csv`, which the user imports into their Learning Tracker app. The outline follows the
Khan Academy / OER **World History Project: Origins to the Present** course (source list: `Plans/worldhistory.txt`).
Activities and duplicate quiz titles from that list have been folded into the topics below.

Look at `Plans/guide-personal-finance/01-money-mindset.md` first to see the file format in use.

## File format

Each `NN-<slug>.md` file holds rows. Every row starts with a marker line:

```
@@ level | TYPE | name | description | PRIORITY
```

and everything after it, up to the next marker, is that row's Markdown note.
- `level`: 1 = unit, 2 = lesson, 3 = topic. `TYPE`: MODULE (levels 1–2) or TOPIC (level 3). `PRIORITY`: MUST / SHOULD / NICE (empty on level 1).
- Never put a `|` in the name or description. Pipes inside the note body (tables) are fine.
- No text before the first marker. File names sort in order.
- Use the names, lesson numbers and priorities from the outline below exactly. Write a one-line description yourself (8–18 words).

## Writing style: Khan Academy World History Project

Write like a WHP article on Khan Academy: a knowledgeable, warm historian explaining things to a curious
high-school or adult learner.
- **Open with a hook**: a vivid scene, a puzzle, or a framing question ("Why would anyone give up hunting for back-breaking farm work?").
- **Plain, lively prose**: short paragraphs (2–4 sentences), concrete details (names, places, objects, numbers), and no textbook fog. Explain every technical term the first time you use it.
- **Zoom in and out**: move between scales (one person or village, a region, the whole world) and say when you do.
- **Show that history is argued**: say how historians know things (sources, archaeology, DNA, texts) and where they disagree. Avoid single-cause stories; note whose voices are missing.
- **Use the three WHP frames** on every topic: **Communities** (how people organize, identify, and govern themselves; social hierarchy, gender, belief), **Production and Distribution** (how people make, trade, and share goods, food and energy; labour; economy), **Networks** (how people, ideas, goods, diseases and technologies move between communities).
- **Analogies**: the user loves them. Open the Big Picture with an everyday analogy and map its parts to the history. Skip only if forced.
- People in graphic biographies (e.g. "Babatha Graphic Bio") get a short **life story** inside the topic named for them: who they were, what their life shows, and how we know about them.
- Be accurate. Give dates as BCE/CE. Where dates or numbers are estimates or debated, say "about", "roughly", or "historians debate". Don't invent quotations. Paraphrase sources rather than quoting long passages. Write everything originally: don't reproduce Khan Academy or OER text.

## Required sections for every TOPIC

These are checked by the build (`guide-world-history/_sections.txt`):

```
## 1. Big Picture
## 2. The Story
## 3. Through the Frames
## 4. Key Terms and Dates
## 5. Think Like a Historian
## 6. Recall
```

1. **Big Picture** (100–180 words): the hook, the analogy mapped onto the topic, and 2–3 sentences on why it matters and where it sits in the timeline.
2. **The Story** (400–750 words, the longest section): narrative with `###` subheadings. Cover causes, key events, people and consequences. Use a timeline or comparison table where it helps.
3. **Through the Frames**: a 3-row table (Frame | What we see here) or three short bold-labelled paragraphs, one per frame.
4. **Key Terms and Dates**: a table of 5–10 rows (Term or date | Meaning).
5. **Think Like a Historian**: 1–2 questions that practise a skill (claim testing, sourcing, causation, comparison, continuity and change over time (CCOT), or contextualization). Name the skill. Put a model answer in `<details><summary>Model answer</summary> … </details>`.
6. **Recall**: 4–6 flashcards, each two lines `Q: …` then `A: …`, with a blank line between cards. Answers are 1–2 sentences.

Target **800–1200 words per topic**.

**MODULE rows**: level 1 (unit) 150–250 words: the era, the big questions, how the lessons connect, and a mini timeline. Level 2 (lesson) 80–180 words: what the lesson covers and the guiding question.

## Check your work

From `D:\mylearn\Plans` run `python -X utf8 build_plan_csv.py guide-world-history _check-wh-<yourunit>.csv`.
The build checks every file in the folder, so errors may come from other agents' files still in progress: fix only
errors in **your** files, then delete your `_check-*.csv`. Don't touch other agents' files or the real CSVs.
Report the files you wrote and the topic count.

---

# Outline

Format: `lesson` lines are level-2 MODULEs, the indented lines under them are level-3 TOPICs `Name [PRIORITY]`.

## Unit 1: Origins of History (file 01-origins-of-history.md)
Level-1 name: `Unit 1 — Origins of History`
- 1.1 History Stories [MUST]
  - What Is History and What Makes It Usable? [MUST]
  - The Danger of a Single Story [MUST]
  - The Historian and the Author: Perspective and Sources [MUST]
- 1.2 History of Many Shapes and Sizes [MUST]
  - Scale in History: Zooming In and Zooming Out [MUST]
  - Claim Testing: Intuition, Authority, Logic, Evidence [MUST]
  - Three-Step Reading: Skim, Question, Read Closely [SHOULD]
- 1.3 History Frames [MUST]
  - What Are the Three Frames? [MUST]
  - The Communities Frame [MUST]
  - The Production and Distribution Frame [MUST]
  - The Networks Frame [MUST]
- 1.4 History and Memory [MUST]
  - History and Memory: How We Remember the Past [MUST]
  - Reading Comics and Graphic Biographies as History [NICE]
  - Collective Learning: How Symbolic Language Made Humans Different [MUST]

## Unit 2: Early Humans, 250,000 BP to 3000 BCE (file 02-early-humans.md)
Level-1 name: `Unit 2 — Early Humans (250,000 BP to 3000 BCE)`
- 2.1 The Earliest Humans [MUST]
  - History and Prehistory: Learning Without Writing [MUST]
  - The Earliest Homo sapiens [MUST]
- 2.2 Migration and Art [MUST]
  - Human Communities Populate the Earth [MUST]
  - When Did Humans Reach the Americas? [SHOULD]
  - Paleolithic Art and Petroglyphs as Evidence [SHOULD]
- 2.3 Foraging Societies [MUST]
  - How Foragers Lived [MUST]
  - Organizing Paleolithic Societies [SHOULD]
- 2.4 The Agricultural Revolution [MUST]
  - The Neolithic Revolution [MUST]
  - The Spread of Agriculture Around the World [MUST]
  - Firestick Farming in Early Australia [NICE]
  - Causation: Thinking About Causes and Effects [MUST]
- 2.5 The Biggest Mistake Humans Ever Made? [MUST]
  - The Transition to Farming: Differing Perspectives [MUST]
  - Agriculture, Population, and the Road to Complex Societies [MUST]

## Unit 3: Early Agrarian Societies, 6000 BCE to 100 CE (file 03-early-agrarian-societies.md)
Level-1 name: `Unit 3 — Early Agrarian Societies (6000 BCE to 100 CE)`
- 3.1 Cities, Societies, and Empires [MUST]
  - Village, City, or State? The Unit 3 Frames [MUST]
- 3.2 Foragers and Village Networks [MUST]
  - Village Networks [MUST]
  - Pastoralists, Nomads, and Foragers [MUST]
- 3.3 The First Cities, States, and Empires [MUST]
  - The Growth of Cities [MUST]
  - What Is a State? [MUST]
  - What Is an Empire? [MUST]
  - Rise of Empires: Akkadians and Assyrians [SHOULD]
  - Sourcing: Who Made This and Why? [MUST]
- 3.4 Ancient Trade Networks [MUST]
  - Regional Trade Networks [MUST]
  - The Standard of Ur [NICE]
  - The Iron Age [SHOULD]
  - Phoenicians: Masters of the Sea [SHOULD]
  - The Hittites and the Battle of Kadesh [NICE]
- 3.5 Early Agrarian Societies [MUST]
  - Introduction to Agrarian Societies [MUST]
  - Contextualization: Placing Events in Their World [MUST]
- 3.6 Ancient Mesopotamia [MUST]
  - Ancient Mesopotamia: Sumer to Babylon [MUST]
  - Mesopotamia and the Hebrew Bible [NICE]
- 3.7 Shang Dynasty China [MUST]
  - Shang Dynasty China [MUST]
- 3.8 Nubia and Ancient Egypt [MUST]
  - Ancient Egypt and the Nile River Valley [MUST]
  - Nubia: Kerma and Kush [SHOULD]
- 3.9 Aksum and Nok Society [SHOULD]
  - Aksum [SHOULD]
  - Nok Society [NICE]
- 3.10 Ancient Americas [MUST]
  - The Olmec and Chavín de Huántar [MUST]
  - Andean Civilizations: Nazca, Moche, Huari, and Tiwanaku [SHOULD]
  - Maya Civilization [MUST]
  - Ancestral Puebloans: Communities of Movement [NICE]
- 3.11 Indus River Valley [MUST]
  - The Indus River Valley Civilization [MUST]
- 3.12 Early Agrarian Societies in Context [MUST]
  - Comparing Early Agrarian Societies [MUST]

## Unit 4 part A: Empires and Belief Systems, 600 BCE to 700 CE (file 04a-belief-systems.md)
Level-1 name: `Unit 4 — Empires and Belief Systems (600 BCE to 700 CE)` (only in 04a)
- 4.1 Empires and Belief Systems [MUST]
  - Belief and Power: The Unit 4 Overview [MUST]
- 4.2 Portable Belief Systems [MUST]
  - Belief vs. Religion: What Makes a Belief System Portable? [MUST]
  - World Religions Before c. 1450: An Overview [MUST]
- 4.3 Confucianism, Legalism, and Daoism [MUST]
  - Confucius and the Hundred Schools of Thought [MUST]
  - Confucianism [MUST]
  - Legalism [MUST]
  - Daoism [MUST]
- 4.4 Hinduism and Buddhism [MUST]
  - The Vedic Period [SHOULD]
  - Hinduism: Brahman, Atman, Samsara, and Moksha [MUST]
  - Early Buddhism: The Life of the Buddha [MUST]
  - Core Ideas of Buddhism [MUST]
- 4.5 Judaism and Christianity [MUST]
  - Zoroastrianism [SHOULD]
  - Early Judaism [MUST]
  - Early Christianity [MUST]
  - The Spread of Christianity [MUST]
- 4.6 Islam [MUST]
  - The Origins of Islam [MUST]
  - Core Beliefs of Islam [MUST]
  - The Spread of Islam [MUST]
- 4.7 Comparing Portable Belief Systems [MUST]
  - Comparing Portable Belief Systems [MUST]
- 4.8 How Do Religions Grow and Change? [MUST]
  - Syncretism: When Beliefs Blend [MUST]
  - Beliefs on the Move: How Religions Spread [SHOULD]

## Unit 4 part B (file 04b-ancient-empires.md, no level-1 row)
- 4.9 Ancient Empires: Persians and Greeks [MUST]
  - The Rise of Persia [MUST]
  - The Greek Polis [MUST]
  - The Greco-Persian Wars [MUST]
  - Classical Greek Society and Culture [MUST]
  - The Peloponnesian War [SHOULD]
  - Alexander the Great and the Macedonian Empire [MUST]
  - The Hellenistic World and the Ptolemaic Dynasty [SHOULD]
- 4.10 Ancient Empires: Mauryan and Gupta [MUST]
  - The Mauryan Empire and Ashoka [MUST]
  - The Gupta Empire [MUST]
- 4.11 Ancient Empires: Zhou and Qin [MUST]
  - The Zhou Dynasty and the Mandate of Heaven [MUST]
  - The Qin Unification of China [MUST]
- 4.12 Comparing Ancient Empires [MUST]
  - The Empire-Builder's Toolkit [MUST]
- 4.13 Ancient Empires: Rome and Han China [MUST]
  - The Roman Republic [MUST]
  - The Punic Wars [SHOULD]
  - From Republic to Empire: The Pax Romana [MUST]
  - Han Dynasty China [MUST]
  - Rome and Han China Compared [MUST]
- 4.14 The Rise and Fall of Empires [MUST]
  - Comparing the Rise of Empires [MUST]
  - Comparing the Fall of Empires [MUST]
  - Continuity and Change Over Time (CCOT) [MUST]
- 4.15 Women in the Ancient World [MUST]
  - Women and Families in Classical Society [MUST]
  - Women in Rome and Han China [SHOULD]
  - Babatha: A Woman's Life in the Documents [NICE]

## Unit 5: Regional Webs, 200 to 1500 CE (file 05-regional-webs.md)
Level-1 name: `Unit 5 — Regional Webs (200 to 1500 CE)`
- 5.1 Collapse and Restructuring [MUST]
  - Regional Webs: The Unit 5 Overview [MUST]
- 5.2 Why Do Empires Collapse? [MUST]
  - Why Empires Fall: Categories of Collapse [MUST]
  - The Fall of Rome [MUST]
  - The Fall of the Han Dynasty [MUST]
  - Justinian and the Byzantine Empire [MUST]
  - Byzantine Culture and Society [SHOULD]
- 5.3 Assessing the Dark Ages [MUST]
  - Was There Ever a Dark Age? [MUST]
- 5.4 Systems Restructure in Europe [MUST]
  - Christendom and the Medieval Church [MUST]
  - Feudalism in Medieval Europe [MUST]
  - Serfdom and the Manor [MUST]
  - Peasant Revolts in Europe [SHOULD]
  - Environment and Trade in the Viking Age [SHOULD]
  - How Did Russia Begin? Kievan Rus [NICE]
  - Introduction to the Crusades [MUST]
- 5.5 Systems Restructure in China [MUST]
  - China Under the Sui and Tang [MUST]
  - Du Huan: A Chinese Traveler in the Abbasid World [NICE]
  - Officials, Exams, and Imperial Edicts [SHOULD]
  - Neo-Confucianism and Zhu Xi [SHOULD]
- 5.6 The Islamic World [MUST]
  - The Caliphates: Rashidun, Umayyad, and Abbasid [MUST]
  - Sunni and Shia Islam [MUST]
  - Dar al-Islam [MUST]
  - The Golden Age of Islam [MUST]
  - Causes and Consequences of the Crusades [MUST]
- 5.7 The Silk Roads [MUST]
  - The Silk Roads [MUST]
  - An Archipelago of Trade: How the Silk Roads Really Worked [SHOULD]
- 5.8 Expanding the Silk Roads [MUST]
  - Indian Ocean Routes [MUST]
  - Prosperity in Song China [MUST]
  - Guilds, Wool, and Trade: Medieval England in a Global Economy [SHOULD]
  - Trans-Saharan Trade Routes [MUST]
  - Mansa Musa and Islam in West Africa [MUST]
  - Classical Japan in the Heian Period [SHOULD]
  - Shoguns, Samurai, and the Japanese Middle Ages [SHOULD]

## Unit 6: The First Global Age, 1200 to 1750 CE (file 06-first-global-age.md)
Level-1 name: `Unit 6 — The First Global Age (1200 to 1750 CE)`
- 6.1 The First Global Age [MUST]
  - The First Global Age: The Unit 6 Overview [MUST]
- 6.2 The Mongol Empire [MUST]
  - Genghis Khan and the Rise of the Mongols [MUST]
  - Why Were the Mongols So Effective? [MUST]
  - Sorqoqtani Beki and Rashid al-Din: Power and Knowledge in the Mongol World [NICE]
  - The Silk Roads Under the Mongols [MUST]
- 6.3 The Black Death [MUST]
  - Trade Networks and the Black Death [MUST]
- 6.4 Cultural Exchange in Afro-Eurasia [MUST]
  - Trade, Technology, and Religion in Afro-Eurasia, 1200 to 1450 [MUST]
  - Travelers' Accounts: Ibn Battuta, Marco Polo, and Others [SHOULD]
  - Rumi and Sufism [NICE]
  - The Renaissance [MUST]
  - The Protestant Reformation [MUST]
- 6.5 Communities in the Americas [MUST]
  - The Americas, 1200 to 1450 [MUST]
  - The Aztec Empire [MUST]
  - Macuilxochitl: A Poet in the Aztec World [NICE]
  - The Inca Empire [MUST]
- 6.6 Trade Routes in the Americas [SHOULD]
  - Long-Distance Trade in the Americas [SHOULD]
  - The World of Chaco [NICE]
- 6.7 Empires Expand [MUST]
  - Gunpowder Empires [MUST]
  - The Ottoman Empire [MUST]
  - The Safavid Empire [SHOULD]
  - The Mughal Empire [MUST]
  - China Under Ming and Qing Rule [MUST]
  - From Muscovy to the Russian Empire [SHOULD]
- 6.8 Age of Exploration [MUST]
  - Origins of Oceanic Connections [MUST]
  - Oceanic Empires, 1450 to 1750 [MUST]
  - Indian Ocean Networks, 1450 to 1750 [SHOULD]
  - Spain, Portugal, and the Creation of a Global Economy [MUST]
- 6.9 The Columbian Exchange [MUST]
  - The Columbian Exchange [MUST]
  - Crops That Grew the World [SHOULD]
  - Conquest and Catastrophe: The Spanish and the Aztecs [MUST]
  - Amonute (Pocahontas): A Life Between Worlds [NICE]
- 6.10 The Transatlantic Slave Trade [MUST]
  - The Transatlantic Slave Trade [MUST]
  - The Slave Trade Through a Ghanaian Lens [SHOULD]
  - Domingos Álvares: An Enslaved Healer's Journey [NICE]
  - Capitalism and Slavery [MUST]

## Unit 7: The Long Nineteenth Century, 1750 to 1914 (file 07-long-nineteenth-century.md)
Level-1 name: `Unit 7 — The Long Nineteenth Century (1750 to 1914 CE)`
- 7.1 The Long Nineteenth Century [MUST]
  - The Long Nineteenth Century: The Unit 7 Overview [MUST]
- 7.2 Enlightenment and Revolution [MUST]
  - The Scientific Revolution [MUST]
  - The Enlightenment [MUST]
  - Sovereignty: Who Should Rule? [MUST]
  - Edmund Burke and the Conservative Response [SHOULD]
- 7.3 Atlantic Revolutions [MUST]
  - The Atlantic Revolutions: An Overview [MUST]
  - The American Revolution and the US Constitution [MUST]
  - The French Revolution: From Estates-General to the Terror [MUST]
  - Napoleon Bonaparte [MUST]
  - The Haitian Revolution [MUST]
  - Latin American Independence Movements [MUST]
  - Manuela Sáenz and Revolutionary Women [NICE]
- 7.4 Nationalism [MUST]
  - The Origins and Impacts of Nationalism [MUST]
  - The Revolutions of 1848 [SHOULD]
  - Unifying Italy and Germany [SHOULD]
- 7.5 The Industrial Revolution [MUST]
  - Origins of the Industrial Revolution [MUST]
  - The Scale of the Industrial Revolution [MUST]
  - Global Transformations and Urbanization [MUST]
- 7.6 Comparing Industrialization in Egypt and Japan [MUST]
  - The Meiji Restoration: Japan's Industrial Revolution [MUST]
  - Muhammad Ali: Egypt's Industrial Revolution [MUST]
  - Comparing Egypt and Japan [MUST]
- 7.7 The Working Class [MUST]
  - Responses to Industrialization [MUST]
  - Capitalism and Socialism [MUST]
  - The Rise of the Proletariat [SHOULD]
- 7.8 Reform Movements [MUST]
  - Why Was Slavery Abolished? Three Theories [MUST]
  - Child Labor and Reform Movements [SHOULD]
  - A World Tour of Women's Suffrage [MUST]
- 7.9 Industrial Imperialism [MUST]
  - Industrial Imperialism: The New Imperialism [MUST]
  - The Scramble for Africa [MUST]
  - The Opium Wars [MUST]
  - Japanese Imperialism [SHOULD]
- 7.10 Resisting Colonialism [MUST]
  - Experiencing Colonialism: Yaa Asantewaa and the Asante [SHOULD]
  - The 1857 Indian Uprising [MUST]
  - Responses to Industrial Imperialism [MUST]

## Unit 8: Global Conflict, 1914 to 1991 (file 08-global-conflict.md)
Level-1 name: `Unit 8 — Global Conflict (1914 to 1991 CE)`
- 8.1 Century of Conflict [MUST]
  - Century of Conflict: The Unit 8 Overview [MUST]
- 8.2 Causes of the First World War [MUST]
  - Empires Before World War I [SHOULD]
  - The MAIN Causes of the First World War [MUST]
  - A Wrong Turn in Sarajevo: The Great War Begins [MUST]
  - The First World War as a Global War [MUST]
- 8.3 The First Total War [MUST]
  - What Is Total War? [MUST]
  - The Western and Eastern Fronts [MUST]
  - Technology in World War I [SHOULD]
  - Other Fronts: Italy, Japan, and the Ottoman Empire [NICE]
  - The United States Enters and the War Ends [MUST]
  - Voices of the War: Helen Fairchild and Rosa Luxemburg [NICE]
- 8.4 A World Remade [MUST]
  - The Paris Peace Conference and the Treaty of Versailles [MUST]
  - Sykes-Picot, the Balfour Declaration, and the Middle East [MUST]
  - The Russian Revolution [MUST]
  - The Mexican Revolution [SHOULD]
  - A Lost Generation [NICE]
- 8.5 Interwar Ideologies [MUST]
  - The Global Great Depression [MUST]
  - What Is Fascism? [MUST]
  - Mussolini and Fascist Italy [SHOULD]
  - Hitler and the Nazis Come to Power [MUST]
  - Internationalism Between the Wars [SHOULD]
  - Authoritarianism Beyond Europe: Phibunsongkhram's Thailand [NICE]
  - China from 1911 to 1949 [MUST]
- 8.6 The Second World War [MUST]
  - Appeasement and the Road to War [MUST]
  - The War in Europe [MUST]
  - The War in the Pacific [MUST]
  - Economics in the Second World War [SHOULD]
  - Nuclear Weapons and the End of the War [MUST]
- 8.7 The Holocaust [MUST]
  - The Holocaust [MUST]
  - Responsibility and Rescue: Manuel Quezon and Others [SHOULD]
- 8.8 The Cold War [MUST]
  - What Was the Cold War? [MUST]
  - Communism in Theory and Practice [MUST]
  - The Arms Race and the Space Race [MUST]
  - The Korean War [SHOULD]
  - The Cuban Missile Crisis [MUST]
  - The Vietnam War [MUST]
  - The Cold War in Latin America: Allende, Pinochet, and US Interventions [SHOULD]
  - The Cold War Around the World and Its End [MUST]
- 8.9 Decolonization [MUST]
  - Independence Movements in the 20th Century [MUST]
  - Comparing Decolonization: India, Vietnam, Nigeria, and Algeria [MUST]
  - Resisting Colonialism Through a Ghanaian Lens [SHOULD]
  - Women in Decolonization [SHOULD]

## Unit 9: Globalization, 1900 to the Present (file 09-globalization.md)
Level-1 name: `Unit 9 — Globalization (1900 CE to the Present)`
- 9.1 Our Interconnected World [MUST]
  - Globalization: The Unit 9 Overview [MUST]
- 9.2 Is Globalization Good or Bad? [MUST]
  - The Upside of Globalization [MUST]
  - The Trouble with Globalization [MUST]
- 9.3 The Global Economy [MUST]
  - Goods Across the World: Global Supply Chains [MUST]
  - Is the World Flat or Spiky? [SHOULD]
  - Migrants in the Global Economy [SHOULD]
- 9.4 The Great Acceleration [MUST]
  - Population Explosion and Environmental Trends [MUST]
  - The Great Acceleration [MUST]
  - The Green Revolution [SHOULD]
  - Eradicating Smallpox [SHOULD]
- 9.5 Global Communities [MUST]
  - International Institutions [MUST]
  - Universal Rights and International Human Rights [MUST]
  - Movements to End Racial Injustice [MUST]
- 9.6 Global Conflicts [MUST]
  - Transnationalism and the Revival of Nationalism [MUST]
  - Why Does Genocide Still Happen? [MUST]
  - September 11, 2001 and the War on Terror [SHOULD]
- 9.7 Experiencing Globalization [MUST]
  - A Century of Refugees [MUST]
  - Benazir Bhutto: Democracy, Islam, and Power in Pakistan [SHOULD]
  - Preserving the Past: Heritage and Repatriation [SHOULD]
  - LaDonna Brave Bull Allard and Indigenous Activism [NICE]
- 9.8 The Anthropocene? [MUST]
  - Humans and Energy [MUST]
  - The Anthropocene [MUST]
  - World History in Review: Big Patterns Across Nine Units [MUST]
