program Prei_26;

uses
  Forms,
  Rei_26 in 'REI_26.PAS' {Rei40_26};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_26, Rei40_26);
  Application.Run;
end.
