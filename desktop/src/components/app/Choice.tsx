import { Tab, TabList, Tabs } from '@/components/application/tabs/tabs'

interface ChoiceProps<T extends string> {
  label: string
  value: T
  choices: Partial<Record<T, string>>
  onChange: (value: T) => void
}

/** A few options side by side, of which one is selected. */
export const Choice = <T extends string>({ label, value, choices, onChange }: ChoiceProps<T>) => (
  <Tabs selectedKey={value} onSelectionChange={(key) => onChange(key as T)} className="w-fit">
    <TabList type="button-minimal" aria-label={label} className="w-fit">
      {Object.entries<string | undefined>(choices).map(([id, text]) => <Tab key={id} id={id}>{text}</Tab>)}
    </TabList>
  </Tabs>
)
