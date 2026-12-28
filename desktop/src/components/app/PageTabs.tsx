import { Tab, TabList, Tabs } from '@/components/application/tabs/tabs'

interface Props<T extends string> {
  label: string
  value: T
  choices: Partial<Record<T, string>>
  onChange: (value: T) => void
}

/** The parts of a page, of which one is open. */
export const PageTabs = <T extends string>({ label, value, choices, onChange }: Props<T>) => (
  <Tabs selectedKey={value} onSelectionChange={(key) => onChange(key as T)}>
    <TabList type="underline" aria-label={label} className="overflow-x-auto">
      {Object.entries<string | undefined>(choices).map(([id, text]) => <Tab key={id} id={id}>{text}</Tab>)}
    </TabList>
  </Tabs>
)
