import { useState } from 'react'

export function StudentSkillsPanel({ skills, saving, actionSkillId, onSave, onDelete }) {
  const [skillName, setSkillName] = useState('')
  const [proficiencyLevel, setProficiencyLevel] = useState('Basic')

  async function submit(event) {
    event.preventDefault()
    const saved = await onSave({ skill_name: skillName.trim(), proficiency_level: proficiencyLevel })
    if (saved) setSkillName('')
  }

  return (
    <section className="student-section">
      <div className="student-section-heading">
        <div>
          <h2>Skills</h2>
          <p>Add skills for job matching and skill-gap analysis.</p>
        </div>
      </div>
      <form className="student-skill-form" onSubmit={submit}>
        <label>
          Skill
          <input value={skillName} onChange={(event) => setSkillName(event.target.value)} maxLength="100" required />
        </label>
        <label>
          Proficiency
          <select value={proficiencyLevel} onChange={(event) => setProficiencyLevel(event.target.value)}>
            <option value="Basic">Basic</option>
            <option value="Intermediate">Intermediate</option>
            <option value="Advanced">Advanced</option>
          </select>
        </label>
        <button type="submit" className="student-primary-button" disabled={saving}>
          {saving ? 'Saving…' : 'Add or update skill'}
        </button>
      </form>
      <ul className="student-skill-list">
        {skills.map((skill) => (
          <li key={skill.skill_id}>
            <span><strong>{skill.skill_name}</strong><small>{skill.proficiency_level}</small></span>
            <button
              type="button"
              className="student-delete-button"
              disabled={actionSkillId === skill.skill_id}
              onClick={() => onDelete(skill)}
            >Remove</button>
          </li>
        ))}
        {skills.length === 0 && <li className="student-empty">No skills added yet.</li>}
      </ul>
    </section>
  )
}
